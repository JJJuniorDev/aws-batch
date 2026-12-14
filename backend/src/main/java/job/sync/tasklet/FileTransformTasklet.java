package dev.awspersonal.batch.job.sync.tasklet;

import dev.awspersonal.batch.config.BatchProperties;
import dev.awspersonal.batch.constants.Constants;
import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.repository.MetadataRepository;
import dev.awspersonal.batch.service.transform.TransformService;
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
 * SYNC_TRANSFORM (passo 12 del flusso)
 * Trasforma ogni file di work/matched/ nella cartella work/output/.
 * Se la trasformazione di un file fallisce, quel file va in work/error/ e gli altri proseguono.
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileTransformTasklet implements Tasklet {

    private final MetadataRepository repository;
    private final TransformService transformService;
    private final BatchProperties props;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path workDir = Path.of(props.workDir());
        Path matchedDir = workDir.resolve(Constants.DIR_MATCHED);
        Path outputDir = workDir.resolve(Constants.DIR_OUTPUT);
        Path errorDir = workDir.resolve(Constants.DIR_ERROR);

        HashMap<String, String> files = JobContext.getMap(chunkContext, Constants.CTX_FILES);
        HashMap<String, String> errors = JobContext.getMap(chunkContext, Constants.CTX_ERRORS);

        int transformed = 0;
        for (Path file : LocalFiles.listFiles(matchedDir)) {
            String fileName = file.getFileName().toString();
            try {
                FileMetadata meta = repository.findByKey(files.get(fileName))
                        .orElseThrow(() -> new IllegalStateException("Metadati spariti da DynamoDB"));
                transformService.transform(file, outputDir, meta);
                transformed++;
                contribution.incrementWriteCount(1);
                log.info("TRANSFORM: {} ok", fileName);
            } catch (Exception e) {
                LocalFiles.moveTo(file, errorDir);
                errors.put(fileName, "Trasformazione fallita: " + e.getMessage());
                log.error("TRANSFORM: {} fallita -> {}", fileName, e.getMessage());
            }
        }

        JobContext.putMap(chunkContext, Constants.CTX_ERRORS, errors);
        log.info("TRANSFORM: {} file trasformati", transformed);
        return RepeatStatus.FINISHED;
    }
}
