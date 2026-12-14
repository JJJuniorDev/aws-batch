package job.sync;

import dev.awspersonal.batch.job.sync.tasklet.FileCleanupTasklet;
import dev.awspersonal.batch.job.sync.tasklet.FileMetadataTasklet;
import dev.awspersonal.batch.job.sync.tasklet.FileSetupTasklet;
import dev.awspersonal.batch.job.sync.tasklet.FileTransformTasklet;
import dev.awspersonal.batch.listener.JobLogListener;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

import static constants.Constants.SYNC_JOB;

/**
 * syncJob: SYNC_SETUP -> SYNC_METADATA -> SYNC_TRANSFORM -> SYNC_CLEANUP
 *
 * JobRepository e PlatformTransactionManager li crea Spring Boot (su H2 in memoria):
 * niente BatchConfig / DataSourceBatchConfig.
 */
@Configuration
public class SyncJobConfiguration {

    @Bean(name = SYNC_JOB)
    public Job syncJob(JobRepository jobRepository,
                       JobLogListener jobLogListener,
                       @Qualifier("syncSetupStep") Step setupStep,
                       @Qualifier("syncMetadataStep") Step metadataStep,
                       @Qualifier("syncTransformStep") Step transformStep,
                       @Qualifier("syncCleanupStep") Step cleanupStep) {
        return new JobBuilder(SYNC_JOB, jobRepository)
                .listener(jobLogListener)
                .start(setupStep)
                .next(metadataStep)
                .next(transformStep)
                .next(cleanupStep)
                .build();
    }

    @Bean
    public Step syncSetupStep(JobRepository jobRepository,
                              PlatformTransactionManager transactionManager,
                              FileSetupTasklet tasklet) {
        return new StepBuilder(SyncSteps.SYNC_SETUP.name(), jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    @Bean
    public Step syncMetadataStep(JobRepository jobRepository,
                                 PlatformTransactionManager transactionManager,
                                 FileMetadataTasklet tasklet) {
        return new StepBuilder(SyncSteps.SYNC_METADATA.name(), jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    @Bean
    public Step syncTransformStep(JobRepository jobRepository,
                                  PlatformTransactionManager transactionManager,
                                  FileTransformTasklet tasklet) {
        return new StepBuilder(SyncSteps.SYNC_TRANSFORM.name(), jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }

    @Bean
    public Step syncCleanupStep(JobRepository jobRepository,
                                PlatformTransactionManager transactionManager,
                                FileCleanupTasklet tasklet) {
        return new StepBuilder(SyncSteps.SYNC_CLEANUP.name(), jobRepository)
                .tasklet(tasklet, transactionManager)
                .build();
    }
}
