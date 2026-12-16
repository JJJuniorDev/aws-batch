package aws.service;

import aws.model.FileMetadata;
import aws.model.TipoFile;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Trasformazione di un tipo di file. Una implementazione per tipo:
 * per gestire un tipo nuovo basta aggiungere una classe @Component.
 */
public interface FileTransformer {

    boolean supports(TipoFile tipo);

    /** Legge input, scrive il risultato in outputDir con lo stesso nome e restituisce il file creato. */
    Path transform(Path input, Path outputDir, FileMetadata meta) throws IOException;
}
