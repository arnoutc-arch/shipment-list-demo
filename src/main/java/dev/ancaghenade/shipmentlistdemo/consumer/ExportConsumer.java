package dev.ancaghenade.shipmentlistdemo.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.ancaghenade.shipmentlistdemo.buckets.BucketName;
import dev.ancaghenade.shipmentlistdemo.repository.S3StorageService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExportConsumer {

    private final S3Client s3Client;
    private final BucketName bucketName;

    @SqsListener("shipment-export-queue")
    public void receive(String message) throws Exception {

        String key =
                "exports/shipment-"
                        + Instant.now().toEpochMilli()
                        + ".json";
        PutObjectRequest request =
                PutObjectRequest.builder()
                        .bucket(bucketName.getShipmentPictureBucket())
                        .key(key)
                        .contentType("application/json")
                        .build();

        s3Client.putObject(
                request,
                RequestBody.fromString(
                        message,
                        StandardCharsets.UTF_8));

        log.info("Export written to S3: {}",
                key);
    }
}
