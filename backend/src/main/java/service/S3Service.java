package dev.awspersonal.batch.service;

import dev.awspersonal.batch.config.AwsProperties;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.DeleteObjectRequest;
import software.amazon.awssdk.services.s3.model.GetObjectRequest;
import software.amazon.awssdk.services.s3.model.ListObjectsV2Request;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;
import software.amazon.awssdk.services.s3.model.S3Object;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Tutte le operazioni su S3 del batch, in un solo posto. */
@Slf4j
@Service
@RequiredArgsConstructor
public class S3Service {

    private final S3Client s3;
    private final AwsProperties aws;

    private String bucket() {
        return aws.s3().bucket();
    }

    /** Chiavi dei file sotto il prefisso, al massimo maxKeys. Il paginator gestisce piu' di 1000 oggetti. */
    public List<String> listKeys(String prefix, int maxKeys) {
        ListObjectsV2Request request = ListObjectsV2Request.builder()
                .bucket(bucket())
                .prefix(prefix)
                .build();

        List<String> keys = new ArrayList<>();
        for (S3Object object : s3.listObjectsV2Paginator(request).contents()) {
            if (object.key().endsWith("/")) {
                continue; // "cartella" vuota creata dalla console
            }
            if (keys.size() >= maxKeys) {
                log.info("Limite di {} file raggiunto: i restanti alla prossima esecuzione", maxKeys);
                break;
            }
            keys.add(object.key());
        }
        return keys;
    }

    public void download(String key, Path target) {
        s3.getObject(GetObjectRequest.builder().bucket(bucket()).key(key).build(), target);
        log.info("Scaricato s3://{}/{} -> {}", bucket(), key, target);
    }

    public void upload(Path file, String key) {
        s3.putObject(PutObjectRequest.builder().bucket(bucket()).key(key).build(), RequestBody.fromFile(file));
        log.info("Caricato {} -> s3://{}/{}", file, bucket(), key);
    }

    public void delete(String key) {
        s3.deleteObject(DeleteObjectRequest.builder().bucket(bucket()).key(key).build());
        log.info("Cancellato s3://{}/{}", bucket(), key);
    }
}
