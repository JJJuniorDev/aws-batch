import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

/**
 * Job "run to completion": parte, elabora un file, termina.
 * Il codice di uscita dice se e' andato bene (0) o no (diverso da 0).
 */
@SpringBootApplication
@ConfigurationPropertiesScan
public class ProcessorJobApplication {

    public static void main(String[] args) {
        System.exit(SpringApplication.exit(SpringApplication.run(ProcessorJobApplication.class, args)));
    }
}
