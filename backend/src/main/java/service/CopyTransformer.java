package dev.awspersonal.batch.service.transform;

import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.model.TipoFile;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;

/**
 * EML e PDF: per ora nessuna trasformazione, il file passa cosi' com'e'.
 * Qui andranno le trasformazioni vere (es. EML -> PDF, estrazione allegati).
 */
@Component
public class CopyTransformer implements FileTransformer {

    @Override
    public boolean supports(TipoFile tipo) {
        return tipo == TipoFile.EML || tipo == TipoFile.PDF;
    }

    @Override
    public Path transform(Path input, Path outputDir, FileMetadata meta) throws IOException {
        return Files.copy(input, outputDir.resolve(input.getFileName()), StandardCopyOption.REPLACE_EXISTING);
    }
}
