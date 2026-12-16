package aws.config;

import aws.model.TipoFile;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.List;
import java.util.Map;

/**
 * Proprieta' "batch.*" di application.yml.
 * Tutta la configurazione in un oggetto tipizzato: niente environment.getProperty("...") sparsi nei tasklet.
 */
@ConfigurationProperties(prefix = "batch")
public record BatchProperties(String workDir, Prefix prefix, Sync sync, Map<TipoFile, Rule> rules) {

    /** Prefissi ("cartelle") sul bucket S3. */
    public record Prefix(String input, String output, String error) {
    }

    public record Sync(int maxFiles) {
    }

    /** Regola di validita' per un tipo di file. */
    public record Rule(long maxSizeBytes, List<String> extensions, List<String> requiredMetadata) {
    }
}
