package dev.ancaghenade.shipmentlistdemo.consumer;

import dev.ancaghenade.shipmentlistdemo.repository.DynamoDBService;
import io.awspring.cloud.sqs.annotation.SqsListener;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
@Slf4j
public class AuditConsumer {

    @SqsListener("shipment-audit-queue")
    public void process(String message){

        log.info("AUDIT CONSUMER RECEIVED: {}", message);
    }
}
