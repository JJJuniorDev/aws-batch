package dev.awspersonal.batch.service.transform;

import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.model.TipoFile;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Sceglie il FileTransformer giusto in base al tipo di file. */
@Service
@RequiredArgsConstructor
public class TransformService {

    /** Spring inietta tutti i bean FileTransformer. */
    private final List<FileTransformer> transformers;

    public Path transform(Path input, Path outputDir, FileMetadata meta) throws IOException {
        TipoFile tipo = TipoFile.from(meta.getTipoFile())
                .orElseThrow(() -> new IllegalArgumentException("Tipo file non gestito: " + meta.getTipoFile()));

        FileTransformer transformer = transformers.stream()
                .filter(t -> t.supports(tipo))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("Nessuna trasformazione per il tipo " + tipo));

        Files.createDirectories(outputDir);
        return transformer.transform(input, outputDir, meta);
    }
}
