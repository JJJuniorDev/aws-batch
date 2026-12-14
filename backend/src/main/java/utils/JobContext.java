package dev.awspersonal.batch.util;

import org.springframework.batch.core.scope.context.ChunkContext;
import org.springframework.batch.item.ExecutionContext;

import java.util.HashMap;

/**
 * Lettura e scrittura dell'ExecutionContext del JOB (non dello step):
 * e' il modo in cui uno step passa dati a quelli successivi.
 */
public final class JobContext {

    private JobContext() {
    }

    private static ExecutionContext of(ChunkContext chunkContext) {
        return chunkContext.getStepContext()
                .getStepExecution()
                .getJobExecution()
                .getExecutionContext();
    }

    /** Mappa salvata con quella chiave, o una mappa vuota se non c'e'. */
    @SuppressWarnings("unchecked")
    public static HashMap<String, String> getMap(ChunkContext chunkContext, String key) {
        Object value = of(chunkContext).get(key);
        return value == null ? new HashMap<>() : new HashMap<>((HashMap<String, String>) value);
    }

    public static void putMap(ChunkContext chunkContext, String key, HashMap<String, String> map) {
        of(chunkContext).put(key, map);
    }
}
