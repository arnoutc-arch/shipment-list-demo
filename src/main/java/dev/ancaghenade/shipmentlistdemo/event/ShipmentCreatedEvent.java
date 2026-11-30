package dev.ancaghenade.shipmentlistdemo.event;

import dev.ancaghenade.shipmentlistdemo.entity.Shipment;
import java.time.Instant;

public record ShipmentCreatedEvent(
    Shipment shipment,
    Instant timestamp
){
}