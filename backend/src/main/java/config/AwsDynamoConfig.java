package config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.DefaultCredentialsProvider;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;

@Configuration
public class AwsDynamoConfig {



    @Bean
    public DynamoDbClient dynamoDbClient(AwsProperties aws) {
        return DynamoDbClient.builder()
                .region(Region.of(aws.region()))
                .credentialsProvider(DefaultCredentialsProvider.create())
                .build();
    }

    /** Client "enhanced": mappa le righe della tabella su classi Java (lo useremo nel repository). */
    @Bean
    public DynamoDbEnhancedClient dynamoDbEnhancedClient(DynamoDbClient dynamoDbClient) {
        return DynamoDbEnhancedClient.builder()
                .dynamoDbClient(dynamoDbClient)
                .build();
    }
}
