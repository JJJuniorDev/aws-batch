package dev.awspersonal.batch.util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.stream.Stream;

/** Operazioni sulla cartella di lavoro locale. */
public final class LocalFiles {

    private LocalFiles() {
    }

    /** Cancella una cartella con tutto il contenuto. Non fa nulla se non esiste. */
    public static void deleteRecursively(Path dir) throws IOException {
        if (!Files.exists(dir)) {
            return;
        }
        List<Path> paths;
        try (Stream<Path> walk = Files.walk(dir)) {
            paths = walk.sorted(Comparator.reverseOrder()).toList(); // prima i file, per ultima la cartella
        }
        for (Path p : paths) {
            Files.delete(p);
        }
    }

    /** File (non cartelle) contenuti direttamente in dir, in ordine di nome. Lista vuota se dir non esiste. */
    public static List<Path> listFiles(Path dir) throws IOException {
        if (!Files.isDirectory(dir)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(dir)) {
            return files.filter(Files::isRegularFile).sorted().toList();
        }
    }

    /** Sposta il file nella cartella indicata (creata se serve). */
    public static Path moveTo(Path file, Path dir) throws IOException {
        Files.createDirectories(dir);
        return Files.move(file, dir.resolve(file.getFileName()), StandardCopyOption.REPLACE_EXISTING);
    }

    /** "input/sub/ordini.csv" -> "ordini.csv" */
    public static String fileNameFromKey(String s3Key) {
        return s3Key.substring(s3Key.lastIndexOf('/') + 1);
    }

    /** SHA-256 del file in esadecimale minuscolo. */
    public static String sha256(Path file) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
        try (InputStream in = Files.newInputStream(file)) {
            byte[] buffer = new byte[8192];
            int read;
            while ((read = in.read(buffer)) > 0) {
                digest.update(buffer, 0, read);
            }
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
