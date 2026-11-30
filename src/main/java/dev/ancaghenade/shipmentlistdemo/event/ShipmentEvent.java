package dev.ancaghenade.shipmentlistdemo.event;

import dev.ancaghenade.shipmentlistdemo.entity.Shipment;

import java.time.Instant;

public record ShipmentEvent(
        String eventType,
        Shipment shipment,
        Instant timestamp
) {
}
