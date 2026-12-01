package dev.ancaghenade.shipmentlistdemo.event.validation;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.networknt.schema.ValidationMessage;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.util.Set;

public class ValidationService {

    private final SchemaCacheService schemaCacheService;
    private final ObjectMapper mapper;

    public ValidationService(
            SchemaCacheService schemaCacheService,
            ObjectMapper mapper){
        this.schemaCacheService = schemaCacheService;
        this.mapper = mapper;
    }

    public void validate(Object payload) throws JsonProcessingException {

        JsonNode jsonNode =
                mapper.readTree(payload.toString());

        Set<ValidationMessage> errors =
                schemaCacheService
                        .getSchema()
                        .validate(jsonNode);

        if(!errors.isEmpty()){
            throw new IllegalArgumentException(
                    errors.toString());
        }
    }
}
