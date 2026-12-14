package job.sync;

/** Step del syncJob, nell'ordine in cui girano. */
public enum SyncSteps {
    /** Scarica i file da S3 input/ nella cartella di lavoro. */
    SYNC_SETUP,
    /** Per ogni file: metadati su DynamoDB presenti e validi? -> matched/ oppure error/. */
    SYNC_METADATA,
    /** Trasforma i file in matched/ -> output/ (o error/ se la trasformazione fallisce). */
    SYNC_TRANSFORM,
    /** Carica output/ ed error/ su S3, aggiorna DynamoDB, cancella da input/ e pulisce. */
    SYNC_CLEANUP
}
