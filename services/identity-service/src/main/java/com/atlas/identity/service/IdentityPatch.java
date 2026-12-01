package com.atlas.identity.service;

import com.atlas.identity.dto.UpdateIdentityRequest;
import com.atlas.identity.model.Identity;
import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Validator;
import org.springframework.stereotype.Component;
import java.util.Set;

@Component
public class IdentityPatch {
    private static final Set<String> EDITABLE_FIELDS = Set.of("firstName", "lastName", "email");
    private final Validator validator;

    public IdentityPatch(Validator validator) {
        this.validator = validator;
    }

    public Identity apply(Identity existing, JsonNode patch) {
        if (!patch.isObject()) {
            throw new IllegalArgumentException("Patch must be a JSON object");
        }
        patch.fieldNames().forEachRemaining(field -> {
            if (!EDITABLE_FIELDS.contains(field)) {
                throw new IllegalArgumentException("Field cannot be updated: " + field);
            }
        });
        UpdateIdentityRequest updated = new UpdateIdentityRequest(
                readField(patch, "firstName", existing.firstName()),
                readField(patch, "lastName", existing.lastName()),
                readField(patch, "email", existing.email()));
        var violations = validator.validate(updated);
        if (!violations.isEmpty()) {
            throw new ConstraintViolationException(violations);
        }
        return new Identity(existing.fid(), existing.frn(), updated.firstName(),
                updated.lastName(), updated.email(), existing.createdAt());
    }

    private String readField(JsonNode patch, String field, String existingValue) {
        if (!patch.has(field)) {
            return existingValue;
        }
        JsonNode value = patch.get(field);
        if (value.isNull()) {
            return null;
        }
        if (!value.isTextual()) {
            throw new IllegalArgumentException(field + " must be a string");
        }
        return value.asText();
    }
}
