package aws;

import lombok.extern.slf4j.Slf4j;
import org.springframework.batch.core.BatchStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobParameters;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.ExitCodeGenerator;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

import java.util.Map;

/**
 * Punto di ingresso. Si lancia indicando il job:
 *   java -jar processor-job.jar syncJob
 *
 * Codice di uscita: 0 = COMPLETED, 1 = job fallito, 2 = job non indicato o inesistente.
 */
@Slf4j
@SpringBootApplication
@ConfigurationPropertiesScan
public class BatchApplication implements CommandLineRunner, ExitCodeGenerator {

    private final JobLauncher jobLauncher;
    /** Tutti i bean Job, per nome del bean (es. "syncJob"). */
    private final Map<String, Job> jobs;
    private int exitCode = 0;

    public BatchApplication(JobLauncher jobLauncher, Map<String, Job> jobs) {
        this.jobLauncher = jobLauncher;
        this.jobs = jobs;
    }

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(BatchApplication.class, args)));
    }

    @Override
    public void run(String... args) throws Exception {
        if (args.length == 0 || !jobs.containsKey(args[0])) {
            log.error("Indica il job da lanciare. Job disponibili: {}", jobs.keySet());
            exitCode = 2;
            return;
        }

        // Parametro sempre diverso: ogni lancio e' una nuova esecuzione
        JobParameters params = new JobParametersBuilder()
                .addLong("run.ts", System.currentTimeMillis())
                .toJobParameters();

        JobExecution execution = jobLauncher.run(jobs.get(args[0]), params);
        exitCode = execution.getStatus() == BatchStatus.COMPLETED ? 0 : 1;
    }

    @Override
    public int getExitCode() {
        return exitCode;
    }
}
