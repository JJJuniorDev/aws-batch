package aws.constants;

public final class Constants {

    // Nomi dei job (argomento da riga di comando)
    public static final String SYNC_JOB = "syncJob";

    // Chiavi dell'ExecutionContext del job (dati passati tra gli step)
    /** nome file locale -> chiave S3 originale. Scritto da SETUP. */
    public static final String CTX_FILES = "sync.files";
    /** nome file locale -> motivo del KO. Scritto da METADATA e TRANSFORM. */
    public static final String CTX_ERRORS = "sync.errors";

    // Sottocartelle della cartella di lavoro locale
    public static final String DIR_INPUT = "input";      // file scaricati da S3
    public static final String DIR_MATCHED = "matched";  // metadati trovati e validi
    public static final String DIR_OUTPUT = "output";    // file trasformati, pronti per S3 output/
    public static final String DIR_ERROR = "error";      // file KO, pronti per S3 error/

    private Constants() {
    }
}