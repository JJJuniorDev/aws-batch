package jobConfiguration;


import stepEnums.FileBatchSteps;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.launch.support.RunIdIncrementer;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.task.TaskExecutor;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.sql.Timestamp;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import org.springframework.batch.core.Job;
import org.springframework.transaction.PlatformTransactionManager;
import tasklets.FileCleanupTasklet;

import static constants.Constants.SYNCHRONIZATION_JOB;

@Configuration
@Slf4j
@RequiredArgsConstructor
public class SyncJobConfiguration {

    @Value("${batch.threadsCorePoolSize}")
    private int threadsCorePoolSize;

    @Bean
    public Timestamp emlInitialTimestamp() {
        var italianTimestamp = LocalDateTime.ofInstant(Instant.ofEpochMilli(System.currentTimeMillis()), ZoneId.of("Europe/Rome"));
        return Timestamp.valueOf(italianTimestamp);
    }

    @Bean
    public TaskExecutor emlTaskExecutor() {
        ThreadPoolTaskExecutor threadPoolTaskExecutor = new ThreadPoolTaskExecutorWithContext();
        threadPoolTaskExecutor.setCorePoolSize(threadsCorePoolSize);
        return threadPoolTaskExecutor;
    }

    @Bean(name = SYNCHRONIZATION_JOB)
    public Job synchronizationJob(
            JobRepository jobRepository,
            PlatformTransactionManager transactionManager,
            SynchronizationJobListener synchronizationListener,
            @Qualifier(value = "stepSetupFile")Step stepSetupFile,
            @Qualifier(value = "stepUnzipFile") Step stepUnzipFile,
            @Qualifier(value = "stepSyncMetadataFile") Step syncMetadataFile,
            @Qualifier(value = "stepCleanUp") Step cleanUp
            ){
        return new JobBuilder(SYNCHRONIZATION_JOB, jobRepository)
                .incrementer(new RunIdIncrementer())
                .listener(synchronizationListener)
                .start(stepSetupFile)
                .next(stepUnzipFile)
                .next(syncMetadataFile)
                .next(cleanUp)
                .build();
    }


    @Bean
    public Step stepFileSetup(
            PlatformTransactionManager transactionManager,
            JobRepository jobRepository,
            FileSetupTasklet fileSetupTasklet
    ) {
        return new StepBuilder(FileBatchSteps.STEP_FILE_SETUP.name(), jobRepository)
                .tasklet(fileSetupTasklet, transactionManager)
                .build();
    }


    @Bean
    public Step stepFileUnzip(
            PlatformTransactionManager transactionManager,
            JobRepository jobRepository,
            FileUnzipTasklet fileUnzipTasklet
    ) {
        return new StepBuilder(FileBatchSteps.STEP_FILE_UNZIP.name(), jobRepository)
                .tasklet(fileUnzipTasklet, transactionManager)
                .build();
    }


    @Bean
    public Step stepFileSynch(
            PlatformTransactionManager transactionManager,
            JobRepository jobRepository,
            FileSynchTasklet fileSynchTasklet
    ) {
        return new StepBuilder(FileBatchSteps.STEP_FILE_SYNCH.name(), jobRepository)
                .tasklet(fileSynchTasklet, transactionManager)
                .build();
    }

    @Bean
    public Step stepCleanupFile(
            PlatformTransactionManager transactionManager,
            JobRepository jobRepository,
            FileCleanupTasklet fileCleanupTasklet
    ) {
        return new StepBuilder(FileBatchSteps.STEP_CLEANUP_FILE.name(), jobRepository)
                .tasklet(fileCleanupTasklet, transactionManager)
                .build();
    }

}
