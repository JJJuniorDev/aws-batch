package dev.awspersonal.batch.service.transform;

import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.model.TipoFile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * CSV: normalizzazione.
 * - separatore uniformato a "," (accetta anche ";")
 * - spazi tolti da ogni cella
 * - righe vuote eliminate
 * Nota: non gestisce celle tra virgolette che contengono il separatore.
 */
@Component
public class CsvTransformer implements FileTransformer {

    @Override
    public boolean supports(TipoFile tipo) {
        return tipo == TipoFile.CSV;
    }

    @Override
    public Path transform(Path input, Path outputDir, FileMetadata meta) throws IOException {
        List<String> lines = Files.readAllLines(input, StandardCharsets.UTF_8);
        Path target = outputDir.resolve(input.getFileName());
        Files.write(target, normalize(lines), StandardCharsets.UTF_8);
        return target;
    }

    static List<String> normalize(List<String> lines) {
        String separator = !lines.isEmpty() && lines.get(0).contains(";") ? ";" : ",";
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            if (line.isBlank()) {
                continue;
            }
            String[] cells = line.split(Pattern.quote(separator), -1);
            out.add(Arrays.stream(cells).map(String::trim).collect(Collectors.joining(",")));
        }
        return out;
    }
}
