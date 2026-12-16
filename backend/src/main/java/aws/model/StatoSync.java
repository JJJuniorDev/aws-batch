package aws.model;

public enum StatoSync {
    /** Scritto dalla Lambda: metadati estratti, in attesa del batch. */
    PENDING,
    /** Il batch ha validato e trasformato il file: risultato in S3 output/. */
    OK,
    /** Il batch ha scartato il file: copia in S3 error/, motivo in erroreSync. */
    KO
}
