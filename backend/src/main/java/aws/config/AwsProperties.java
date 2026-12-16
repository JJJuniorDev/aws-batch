package aws.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Proprieta' "aws.*" di application.yml. */
@ConfigurationProperties(prefix = "aws")
public record AwsProperties(String region, S3 s3, Dynamodb dynamodb) {

    public record S3(String bucket) {
    }

    public record Dynamodb(String table) {
    }
}

