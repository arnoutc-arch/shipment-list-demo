package dev.ancaghenade.shipmentlistdemo.consumer;

import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class DownloadConsumer {

    @SqsListener("shipment-download-queue")
    public void receive(String message){

        log.info(
                "DOWNLOAD CONSUMER PROCESSING {}", message
        );
    }
}
