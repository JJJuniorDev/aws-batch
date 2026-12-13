package listener;

import lombok.Getter;
import org.slf4j.MDC;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionListener;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.beans.factory.annotation.Autowired;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

@Getter
@Component
@Slf4j
public class FileJobListener implements JobExecutionListener {

    @Autowired
    private JobLauncher jobLauncher;


    @Override public void beforeJob(JobExecution jobExecution) {
        // Inserisce l'id dell’esecuzione nel contesto di logging
        MDC.put("batchId", buildBatchId());
    }

    @Override
    public void afterJob(JobExecution jobExecution) {
        MDC.remove("batchId");

        if (jobExecution.getStatus() == BatchStatus.COMPLETED) {
            log.info("JOB FINISHED! ");
        }
    }



    private String buildBatchId() {
        StringBuilder batchId = new StringBuilder();
        batchId.append("SYNCHRONIZATION");
        batchId.append(formatDateYYMMGGhhmmss());

        return batchId.toString();
    }

    public String formatDateYYMMGGhhmmss(){
        LocalDateTime now = LocalDateTime.now();
        DateTimeFormatter format = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");
        return now.format(format);
    }
    }

