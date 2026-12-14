package dev.awspersonal.batch.listener;

import lombok.extern.slf4j.Slf4j;
import org.slf4j.MDC;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Comune a tutti i job: batchId nei log (MDC), esito e durata a fine job.
 */
@Slf4j
@Component
public class JobLogListener implements JobExecutionListener {

    private static final DateTimeFormatter ID_FORMAT = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    @Override
    public void beforeJob(JobExecution jobExecution) {
        String jobName = jobExecution.getJobInstance().getJobName();
        MDC.put("batchId", jobName + "-" + LocalDateTime.now().format(ID_FORMAT));
        log.info("Job {} avviato", jobName);
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        long seconds = Duration.between(jobExecution.getStartTime(), LocalDateTime.now()).toSeconds();
        log.info("Job {} terminato: {} in {} s",
                jobExecution.getJobInstance().getJobName(), jobExecution.getStatus(), seconds);
        jobExecution.getAllFailureExceptions()
                .forEach(e -> log.error("Errore: {}", e.getMessage()));
        MDC.remove("batchId");
    }
}
