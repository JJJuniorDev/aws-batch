package aws.model;

import java.util.Arrays;
import java.util.Optional;

public enum TipoFile {
    CSV,
    EML,
    PDF;

    /** Converte il valore salvato su DynamoDB; vuoto se mancante o non gestito. */
    public static Optional<TipoFile> from(String value) {
        if (value == null) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(t -> t.name().equalsIgnoreCase(value.trim()))
                .findFirst();
    }
}
