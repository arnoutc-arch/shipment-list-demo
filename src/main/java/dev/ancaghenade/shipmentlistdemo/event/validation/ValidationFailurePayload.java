package dev.ancaghenade.shipmentlistdemo.event.validation;

import lombok.AllArgsConstructor;
import lombok.Data;

@Data
@AllArgsConstructor
public class ValidationFailurePayload {

    private String validationError;
    private String originalEvent;
}
