package dev.awspersonal.batch.service;

import dev.awspersonal.batch.config.BatchProperties;
import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.model.TipoFile;
import dev.awspersonal.batch.util.LocalFiles;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Passo "metadati validi per le regole?".
 * Le regole stanno in application.yml (batch.rules), una per tipo di file.
 */
@Component
@RequiredArgsConstructor
public class MetadataValidator {

    private final BatchProperties props;

    /** Esito della validazione: valido, oppure non valido con il motivo. */
    public record Result(boolean valid, String motivo) {

        public static Result ok() {
            return new Result(true, null);
        }

        public static Result ko(String motivo) {
            return new Result(false, motivo);
        }
    }

    public Result validate(Path file, FileMetadata meta) throws IOException {
        // 1. La Lambda deve aver estratto i metadati senza errori
        if (!"OK".equals(meta.getStatoLambda())) {
            return Result.ko("Estrazione metadati fallita: " + meta.getErroreLambda());
        }

        // 2. Tipo gestito e con una regola
        Optional<TipoFile> tipo = TipoFile.from(meta.getTipoFile());
        if (tipo.isEmpty()) {
            return Result.ko("Tipo file non gestito: " + meta.getTipoFile());
        }
        BatchProperties.Rule rule = props.rules() == null ? null : props.rules().get(tipo.get());
        if (rule == null) {
            return Result.ko("Nessuna regola configurata per il tipo " + tipo.get());
        }

        // 3. Estensione coerente con il tipo
        String name = file.getFileName().toString().toLowerCase(Locale.ROOT);
        if (rule.extensions() != null && rule.extensions().stream().noneMatch(name::endsWith)) {
            return Result.ko("Estensione non valida per il tipo " + tipo.get());
        }

        // 4. Dimensione
        long size = Files.size(file);
        if (size > rule.maxSizeBytes()) {
            return Result.ko("File troppo grande: " + size + " byte (max " + rule.maxSizeBytes() + ")");
        }

        // 5. Integrita': il file e' quello su cui la Lambda ha calcolato il checksum
        if (meta.getChecksumSha256() != null && !meta.getChecksumSha256().equalsIgnoreCase(LocalFiles.sha256(file))) {
            return Result.ko("Checksum diverso da quello registrato dalla Lambda");
        }

        // 6. Metadati obbligatori presenti e non vuoti
        Map<String, String> metadati = meta.getMetadati() == null ? Map.of() : meta.getMetadati();
        List<String> mancanti = rule.requiredMetadata() == null ? List.of() : rule.requiredMetadata().stream()
                .filter(k -> metadati.get(k) == null || metadati.get(k).isBlank())
                .toList();
        if (!mancanti.isEmpty()) {
            return Result.ko("Metadati obbligatori mancanti: " + String.join(", ", mancanti));
        }

        return Result.ok();
    }
}
