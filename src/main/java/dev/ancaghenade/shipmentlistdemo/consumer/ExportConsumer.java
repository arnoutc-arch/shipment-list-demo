package dev.ancaghenade.shipmentlistdemo.consumer;

import com.fasterxml.jackson.databind.ObjectMapper;
import dev.ancaghenade.shipmentlistdemo.repository.S3StorageService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;
import software.amazon.awssdk.services.s3.S3Client;

import java.nio.file.Files;
import java.nio.file.Path;

@Component
@RequiredArgsConstructor
@Slf4j
public class ExportConsumer {

    private final ObjectMapper mapper;

    @SqsListener("shipment-export-queue")
    public void receive(String message) throws Exception {

        Path exportDir = Path.of("exports");

        Files.createDirectories(exportDir);

        Path exportFile =
                exportDir.resolve(
                        "export-" +
                                System.currentTimeMillis() +
                                ".json");

        Files.writeString(
                exportFile,
                message);

        log.info("Export file created {}",
                exportFile);
    }
}
