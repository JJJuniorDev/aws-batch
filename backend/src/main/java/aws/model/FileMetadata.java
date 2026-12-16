package aws.model;

import lombok.Data;
import lombok.NoArgsConstructor;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbBean;
import software.amazon.awssdk.enhanced.dynamodb.mapper.annotations.DynamoDbPartitionKey;

import java.util.Map;

/**
 * Una riga della tabella DynamoDB dei metadati: una per file caricato.
 *
 * Chi scrive cosa:
 * - Lambda: tutti i campi tranne quelli "sync", con statoSync = PENDING
 * - Batch:  statoSync, erroreSync, outputKey, updatedAt
 */
@Data
@NoArgsConstructor
@DynamoDbBean
public class FileMetadata {

    /** Chiave primaria: chiave S3 del file, es. "input/3f2a9c-ordini.csv". */
    private String fileKey;

    // --- Dati del file (Lambda) ---
    private String nomeOriginale;      // nome scelto dall'utente, es. "ordini.csv"
    private String tipoFile;           // CSV | EML | PDF (vedi TipoFile)
    private String contentType;        // es. "text/csv"
    private Long dimensioneBytes;
    private String checksumSha256;     // per verificare che il file non sia cambiato
    private String caricatoDa;         // utente della UI

    /** Metadati estratti dal contenuto, diversi per tipo (es. CSV: numeroRighe, colonne). */
    private Map<String, String> metadati;

    // --- Esito estrazione (Lambda) ---
    private String statoLambda;        // OK | KO
    private String erroreLambda;

    // --- Esito sincronizzazione (Batch) ---
    private String statoSync;          // PENDING | OK | KO (vedi StatoSync)
    private String erroreSync;
    private String outputKey;          // dove e' finito il file: output/... oppure error/...

    // --- Audit ---
    private String createdAt;          // ISO-8601, es. 2026-12-14T15:30:00Z
    private String updatedAt;

    /** Lombok non genera questo getter perche' e' gia' scritto: serve per l'annotazione della chiave. */
    @DynamoDbPartitionKey
    public String getFileKey() {
        return fileKey;
    }
}
