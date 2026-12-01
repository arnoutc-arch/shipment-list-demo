package dev.ancaghenade.shipmentlistdemo.event.validation;

import com.networknt.schema.JsonSchema;
import com.networknt.schema.JsonSchemaFactory;
import com.networknt.schema.SpecVersion;
import lombok.extern.slf4j.Slf4j;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Service;

import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;

@Service
@Slf4j
public class SchemaCacheService {

    private volatile JsonSchema schema;

    public JsonSchema getSchema() {

        if (schema == null) {
            loadSchema();
        }

        return schema;
    }

    private synchronized void loadSchema() {

        log.info("Loading schema cache");

        try{

            ClassPathResource resource =
                    new ClassPathResource(
                            "schema/shipment-created-schema.json");

            String schemaJson =
                    new String(
                            resource.getInputStream()
                                    .readAllBytes(),
                            StandardCharsets.UTF_8);

            JsonSchemaFactory factory =
                    JsonSchemaFactory.getInstance(
                            SpecVersion.VersionFlag.V7);

            schema = factory.getSchema(schemaJson);

            log.info("Schema loaded into cache");

        } catch (Exception e) {
            throw new RuntimeException(
                    "Unable to load schema", e);
        }
    }
}