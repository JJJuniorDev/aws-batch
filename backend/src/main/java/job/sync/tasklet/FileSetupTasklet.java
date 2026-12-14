package dev.awspersonal.batch.job.sync.tasklet;

import dev.awspersonal.batch.config.BatchProperties;
import dev.awspersonal.batch.constants.Constants;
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

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;

/**
 * SYNC_SETUP
 * 1. ricrea pulita la cartella di lavoro (toglie residui di un'esecuzione fallita)
 * 2. scarica in work/input/ i file presenti sotto S3 input/
 * 3. salva nel job la mappa nome file -> chiave S3, usata da tutti gli step successivi
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class FileSetupTasklet implements Tasklet {

    private final S3Service s3Service;
    private final BatchProperties props;

    @Override
    public RepeatStatus execute(StepContribution contribution, ChunkContext chunkContext) throws Exception {
        Path workDir = Path.of(props.workDir());
        LocalFiles.deleteRecursively(workDir);
        Path inputDir = Files.createDirectories(workDir.resolve(Constants.DIR_INPUT));

        List<String> keys = s3Service.listKeys(props.prefix().input(), props.sync().maxFiles());

        HashMap<String, String> files = new HashMap<>();
        for (String key : keys) {
            String fileName = LocalFiles.fileNameFromKey(key);
            s3Service.download(key, inputDir.resolve(fileName));
            files.put(fileName, key);
            contribution.incrementReadCount();
        }

        JobContext.putMap(chunkContext, Constants.CTX_FILES, files);
        log.info("SETUP: {} file scaricati in {}", files.size(), inputDir.toAbsolutePath());
        return RepeatStatus.FINISHED;
    }
}
