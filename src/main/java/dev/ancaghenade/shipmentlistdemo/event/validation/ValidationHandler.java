package dev.ancaghenade.shipmentlistdemo.event.validation;

import com.amazonaws.services.lambda.runtime.Context;
import com.amazonaws.services.lambda.runtime.RequestHandler;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequest;
import software.amazon.awssdk.services.eventbridge.model.PutEventsRequestEntry;
import software.amazon.awssdk.services.sqs.SqsAsyncClient;
import software.amazon.awssdk.services.sqs.model.SendMessageRequest;

import java.net.URI;
import java.util.Map;

@Slf4j
public class ValidationHandler implements RequestHandler<Map<String,Object>, String> {

    private final ValidationService validationService;
    private final EventBridgeClient eventBridgeClient;
    private final SqsAsyncClient sqsClient;
    private final ObjectMapper objectMapper;

    public ValidationHandler(){

        this.objectMapper = new ObjectMapper();

        SchemaCacheService schemaCacheService = new SchemaCacheService();

        this.validationService = new ValidationService(schemaCacheService, objectMapper);

        this.eventBridgeClient = EventBridgeClient
                .builder()
                .region(Region.US_EAST_1)
                .endpointOverride(
                        URI.create("http://host.docker.internal:4566"))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(
                                        "test",
                                        "test")))
                .build();

        this.sqsClient =
                SqsAsyncClient
                        .builder()
                        .region(Region.US_EAST_1)
                        .endpointOverride(
                                URI.create("http://host.docker.internal:4566"))
                        .credentialsProvider(
                                StaticCredentialsProvider.create(
                                        AwsBasicCredentials.create(
                                                "test",
                                                "test")))
                        .build();

        this.validatedBusName =
                System.getenv("VALIDATED_BUS_NAME");

        this.dlqUrl =
                System.getenv("VALIDATION_DLQ_URL");
    }

    @Value("${aws.eventbridge.validated-bus-name:shipment-validated-bus}")
    private String validatedBusName;

    @Value("${aws.validation.dlq-url}")
    private String dlqUrl;

    @Override
    public String handleRequest(
            Map<String, Object> input,
            Context context) {

        try {

            String eventJson = objectMapper.writeValueAsString(input);

            JsonNode eventNode = objectMapper.readTree(eventJson);

            JsonNode shipmentNode =
                    eventNode.path("detail")
                            .path("shipment");

            log.info("Payload being validated: {}",
                    objectMapper.writerWithDefaultPrettyPrinter()
                            .writeValueAsString(shipmentNode));

            validationService.validate(shipmentNode);

            publishValidatedEvent(objectMapper.writeValueAsString(eventNode));

            log.info("Shipment event validated successfully");

            return "VALID";

        } catch (Exception e) {

            log.error("Shipment validation failed", e);

            try {
                publishToDlq(
                        objectMapper.writeValueAsString(input),
                        e.getMessage());
            } catch (JsonProcessingException ex) {
                throw new RuntimeException(ex);
            }

            return "INVALID";
        }
    }

    private void publishValidatedEvent(
            String eventJson) {
        var response =
        eventBridgeClient.putEvents(
                PutEventsRequest.builder()
                        .entries(
                                PutEventsRequestEntry.builder()
                                        .eventBusName(
                                                validatedBusName)
                                        .source(
                                                "shipment-demo")
                                        .detailType(
                                                "ShipmentCreated")
                                        .detail(
                                                eventJson)
                                        .build())
                        .build());

        log.info("Publishing validated event: {}", eventJson);
        log.info("PutEvents response: {}", response);
    }

    private void publishToDlq(
            String eventJson,
            String reason) {

        try {

            ValidationFailurePayload payload =
                    new ValidationFailurePayload(
                            reason,
                            eventJson);

            sqsClient.sendMessage(
                    SendMessageRequest.builder()
                            .queueUrl(dlqUrl)
                            .messageBody(
                                    objectMapper.writeValueAsString(
                                            payload))
                            .build());

        } catch (Exception ex) {

            log.error(
                    "Unable to write event to DLQ",
                    ex);
        }
    }
}