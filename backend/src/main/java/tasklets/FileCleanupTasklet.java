package tasklets;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.item.ExecutionContext;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Component;
import repository.MetadataRepository;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

@Component
@RequiredArgsConstructor
@Slf4j
public class FileCleanupTasklet {

    private final S3Client s3;
    private final MetadataRepository repository;
    private final String bucket;
    private final Path workDir;



    //inserire nuovo repo

    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path outputDir = workDir.resolve("output");
        Path errorDir = workDir.resolve("error");

        List<String> ok = uploadAll(outputDir, outputPrefix);   // carica su S3 e restituisce i nomi dei file
        List<String> ko = uploadAll(errorDir, errorPrefix);

        //aggiorna DynamoDB: StatoSync = OK per i primi e KO per i secondi
        ok.forEach(f -> repository.updateStatoSync(f, "OK"));
        ko.forEach(f -> repository.updateStatoSync(f, "KO"));
        //cancella da S3 input/ i file che il SETUP aveva scaricato, perché ormai sono stati gestiti
        deleteFromInput(downloadedKeys);   // le chiavi le leggi dall'ExecutionContext, salvate dal SETUP
      //CANCELLAZIONE FILES
        if (!Files.exists(workDir)) {
            log.info(("Non ci sono file da cancellare."));
        }
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(workDir)) {
            // ordine inverso: prima i file, per ultima la cartella
            paths = walk.sorted(Comparator.reverseOrder()).toList();
        }
        for (Path p : paths) {
            Files.delete(p);
        }
        //FINE CANCELLAZIONE
        log.info("Cleanup completato: {} OK, {} KO", ok.size(), ko.size());
        return RepeatStatus.FINISHED;
    }



    /** Carica su S3 (sotto prefix) tutti i file della cartella. Restituisce i nomi caricati. */
    private List<String> uploadAll(Path dir, String prefix) throws IOException {
        List<String> uploaded = new ArrayList<>();
        if (!Files.isDirectory(dir)) {
            return uploaded;   // cartella non creata = nessun file in quell'esito
        }
        try (Stream<Path> files = Files.list(dir)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                String name = file.getFileName().toString();
                s3.putObject(PutObjectRequest.builder().bucket(bucket).key(prefix + name).build(),
                        RequestBody.fromFile(file));
                uploaded.add(name);
                log.info("Caricato {} -> s3://{}/{}{}", file, bucket, prefix, name);
            }
        }
        return uploaded;
    }

    /** Cancella da S3 le chiavi indicate. */
    private void deleteFromInput(List<String> keys) {
        for (String key : keys) {
            s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket).key(key).build());
            log.info("Cancellato s3://{}/{}", bucket, key);
        }
    }

    /** Legge dall'ExecutionContext del job la lista salvata dal SETUP. */
    @SuppressWarnings("unchecked")
    private List<String> getDownloadedKeys(ChunkContext chunkContext) {
        ExecutionContext jobContext = chunkContext.getStepContext()
                .getStepExecution().getJobExecution().getExecutionContext();
        Object keys = jobContext.get(SyncSetupTasklet.CTX_DOWNLOADED_KEYS);
        return keys == null ? List.of() : (List<String>) keys;
    }
}
}
