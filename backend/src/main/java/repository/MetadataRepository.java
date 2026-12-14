package dev.awspersonal.batch.repository;

import dev.awspersonal.batch.config.AwsProperties;
import dev.awspersonal.batch.model.FileMetadata;
import dev.awspersonal.batch.model.StatoSync;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Repository;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbEnhancedClient;
import software.amazon.awssdk.enhanced.dynamodb.DynamoDbTable;
import software.amazon.awssdk.enhanced.dynamodb.Expression;
import software.amazon.awssdk.enhanced.dynamodb.Key;
import software.amazon.awssdk.enhanced.dynamodb.TableSchema;
import software.amazon.awssdk.enhanced.dynamodb.model.UpdateItemEnhancedRequest;
import software.amazon.awssdk.services.dynamodb.model.ConditionalCheckFailedException;

import java.time.Instant;
import java.util.Optional;

@Slf4j
@Repository
public class MetadataRepository {

    private final DynamoDbTable<FileMetadata> table;

    public MetadataRepository(DynamoDbEnhancedClient enhancedClient, AwsProperties aws) {
        this.table = enhancedClient.table(aws.dynamodb().table(), TableSchema.fromBean(FileMetadata.class));
    }

    public Optional<FileMetadata> findByKey(String fileKey) {
        return Optional.ofNullable(table.getItem(Key.builder().partitionValue(fileKey).build()));
    }

    /**
     * Aggiorna solo i campi di esito, lasciando intatti quelli scritti dalla Lambda.
     * Non crea righe nuove: se la riga non esiste (metadati mai arrivati) restituisce false.
     */
    public boolean updateEsitoSync(String fileKey, StatoSync stato, String errore, String outputKey) {
        FileMetadata update = new FileMetadata();
        update.setFileKey(fileKey);
        update.setStatoSync(stato.name());
        update.setErroreSync(errore);
        update.setOutputKey(outputKey);
        update.setUpdatedAt(Instant.now().toString());

        try {
            table.updateItem(UpdateItemEnhancedRequest.builder(FileMetadata.class)
                    .item(update)
                    .ignoreNulls(true)   // i campi null non sovrascrivono quelli esistenti
                    .conditionExpression(Expression.builder()
                            .expression("attribute_exists(fileKey)")
                            .build())
                    .build());
            log.info("DynamoDB: statoSync = {} per {}", stato, fileKey);
            return true;
        } catch (ConditionalCheckFailedException e) {
            log.warn("DynamoDB: nessuna riga per {}, esito {} non registrato", fileKey, stato);
            return false;
        }
    }
}
