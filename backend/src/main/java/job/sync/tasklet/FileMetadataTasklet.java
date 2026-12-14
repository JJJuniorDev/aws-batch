package dev.awspersonal.batch.job.sync.tasklet;

import dev.awspersonal.batch.config.BatchProperties;
import dev.awspersonal.batch.constants.Constants;
import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.repository.MetadataRepository;
import dev.awspersonal.batch.service.MetadataValidator;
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
import java.util.Map;
import java.util.Optional;

/**
 * SYNC_METADATA (passi 10 e 11 del flusso)
 * Per ogni file scaricato:
 * - cerca i metadati su DynamoDB (chiave = chiave S3 del file)
 * - li valida con le regole del suo tipo
 * - sposta il file in work/matched/ se valido, in work/error/ (con il motivo) se no
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileMetadataTasklet implements Tasklet {

    private final MetadataRepository repository;
    private final MetadataValidator validator;
    private final BatchProperties props;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path workDir = Path.of(props.workDir());
        Path inputDir = workDir.resolve(Constants.DIR_INPUT);
        Path matchedDir = workDir.resolve(Constants.DIR_MATCHED);
        Path errorDir = workDir.resolve(Constants.DIR_ERROR);

        HashMap<String, String> files = JobContext.getMap(chunkContext, Constants.CTX_FILES);
        HashMap<String, String> errors = JobContext.getMap(chunkContext, Constants.CTX_ERRORS);

        int matched = 0;
        for (Map.Entry<String, String> entry : files.entrySet()) {
            String fileName = entry.getKey();
            String s3Key = entry.getValue();
            Path file = inputDir.resolve(fileName);

            Optional<FileMetadata> meta = repository.findByKey(s3Key);
            MetadataValidator.Result result = meta.isPresent()
                    ? validator.validate(file, meta.get())
                    : MetadataValidator.Result.ko("Metadati non trovati su DynamoDB");

            if (result.valid()) {
                LocalFiles.moveTo(file, matchedDir);
                matched++;
                log.info("MATCH: {}", fileName);
            } else {
                LocalFiles.moveTo(file, errorDir);
                errors.put(fileName, result.motivo());
                log.warn("NO MATCH: {} -> {}", fileName, result.motivo());
            }
        }

        JobContext.putMap(chunkContext, Constants.CTX_ERRORS, errors);
        log.info("METADATA: {} validi, {} scartati", matched, files.size() - matched);
        return RepeatStatus.FINISHED;
    }
}
