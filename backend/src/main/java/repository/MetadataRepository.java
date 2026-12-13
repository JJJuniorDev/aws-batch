package repository;


import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.services.dynamodb.DynamoDbClient;
import software.amazon.awssdk.services.dynamodb.model.AttributeValue;
import software.amazon.awssdk.services.dynamodb.model.UpdateItemRequest;

import java.util.Map;

@Repository
public class MetadataRepository {

    private static final Logger log = LoggerFactory.getLogger(MetadataRepository.class);

    private final DynamoDbClient dynamo;
    private final String table;

    public MetadataRepository(DynamoDbClient dynamo, @Value("${aws.dynamodb.table}") String table) {
        this.dynamo = dynamo;
        this.table = table;
    }

    /** Imposta StatoSync sulla riga con chiave NomeFile = fileName. */
    public void updateStatoSync(String fileName, String stato) {
        dynamo.updateItem(UpdateItemRequest.builder()
                .tableName(table)
                .key(Map.of("NomeFile", AttributeValue.fromS(fileName)))
                .updateExpression("SET StatoSync = :s")
                .expressionAttributeValues(Map.of(":s", AttributeValue.fromS(stato)))
                .build());
        log.info("StatoSync = {} per {}", stato, fileName);
    }
}