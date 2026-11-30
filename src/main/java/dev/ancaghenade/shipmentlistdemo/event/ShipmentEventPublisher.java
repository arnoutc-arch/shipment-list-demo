package dev.ancaghenade.shipmentlistdemo.event;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import dev.ancaghenade.shipmentlistdemo.entity.Shipment;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;

import java.time.Instant;

@Service
@RequiredArgsConstructor
@Slf4j
public class ShipmentEventPublisher {

    @Value("${aws.eventbridge.bus-name}")
    private String eventBusName;

    private final EventBridgeClient eventBridgeClient;
    private final ObjectMapper mapper;

    public void publishShipmentCreated(
            Shipment shipment){
        try {
        ShipmentEvent event =
                new ShipmentEvent(
                        "SHIPMENT_CREATED",
                        shipment,
                        Instant.now());

        PutEventsRequestEntry entry =
                null;
            entry = PutEventsRequestEntry.builder()
                    .source("shipment-demo")
                    .detailType("ShipmentCreated")
                    .eventBusName(eventBusName)
                    .detail(
                            mapper.writeValueAsString(event))
                    .build();

        eventBridgeClient.putEvents(
                PutEventsRequest.builder()
                        .entries(entry)
                        .build());

        log.info(
                "Published shipment event {}",
                shipment.getShipmentId());

    } catch (JsonProcessingException e) {
        throw new RuntimeException(
                "Failed to publish shipment event",
                e);
    }
  }
}
