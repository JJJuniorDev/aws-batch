package dev.awspersonal.batch.job.sync.tasklet;

import dev.awspersonal.batch.config.BatchProperties;
import dev.awspersonal.batch.constants.Constants;
import dev.awspersonal.batch.model.StatoSync;
import dev.awspersonal.batch.repository.MetadataRepository;
import dev.awspersonal.batch.service.S3Service;
import dev.awspersonal.batch.util.JobContext;
import dev.awspersonal.batch.util.LocalFiles;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.StepContribution;
import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.core.step.tasklet.Tasklet;
import org.springframework.batch.repeat.RepeatStatus;
import org.springframework.stereotype.Component;

import java.nio.file.Path;
import java.util.HashMap;

/**
 * SYNC_CLEANUP (passi 13 e 14 del flusso)
 * 1. work/output/ -> S3 output/  + DynamoDB statoSync = OK
 * 2. work/error/  -> S3 error/   + DynamoDB statoSync = KO con il motivo
 * 3. cancella da S3 input/ i file scaricati dal SETUP
 * 4. cancella la cartella di lavoro
 *
 * L'ordine conta: input/ si cancella solo dopo che output/, error/ e DynamoDB sono aggiornati.
 * Se il job si ferma prima, i file restano in input/ e la prossima esecuzione li riprende.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileCleanupTasklet implements Tasklet {

    private final S3Service s3Service;
    private final MetadataRepository repository;
    private final BatchProperties props;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path workDir = Path.of(props.workDir());
        HashMap<String, String> files = JobContext.getMap(chunkContext, Constants.CTX_FILES);
        HashMap<String, String> errors = JobContext.getMap(chunkContext, Constants.CTX_ERRORS);

        // 1. Esiti OK
        int ok = 0;
        for (Path file : LocalFiles.listFiles(workDir.resolve(Constants.DIR_OUTPUT))) {
            String fileName = file.getFileName().toString();
            String outputKey = props.prefix().output() + fileName;
            s3Service.upload(file, outputKey);
            repository.updateEsitoSync(files.get(fileName), StatoSync.OK, null, outputKey);
            ok++;
        }

        // 2. Esiti KO
        int ko = 0;
        for (Path file : LocalFiles.listFiles(workDir.resolve(Constants.DIR_ERROR))) {
            String fileName = file.getFileName().toString();
            String errorKey = props.prefix().error() + fileName;
            s3Service.upload(file, errorKey);
            repository.updateEsitoSync(files.get(fileName), StatoSync.KO, errors.get(fileName), errorKey);
            ko++;
        }

        // 3. Input gestiti
        for (String inputKey : files.values()) {
            s3Service.delete(inputKey);
        }

        // 4. Cartella di lavoro
        LocalFiles.deleteRecursively(workDir);

        log.info("CLEANUP: {} OK, {} KO, {} file tolti da input/", ok, ko, files.size());
        return RepeatStatus.FINISHED;
    }
}
