package dev.ancaghenade.shipmentlistdemo.config;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.eventbridge.EventBridgeClient;
import software.amazon.awssdk.services.sqs.SqsClient;

import java.net.URI;

@Configuration
public class AWSConfig {

    @Value("${aws.eventbridge.endpoint}")
    private String eventBridgeEndpoint;

    @Bean
    public EventBridgeClient eventBridgeClient(){

        return EventBridgeClient.builder()
                .region(Region.US_EAST_1)
                .endpointOverride(
                        URI.create(eventBridgeEndpoint))
                .credentialsProvider(
                        StaticCredentialsProvider.create(
                                AwsBasicCredentials.create(
                                        "test",
                                        "test")))
                .build();
    }
}
