package com.example.crm.error;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * A business-rule validation failure tied to request fields, such as a companyId or contactId that
 * does not exist. Maps to 400 with the same "errors" field map as bean validation failures.
 */
public class FieldValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public FieldValidationException(String field, String message) {
        this(Map.of(field, message));
    }

    public FieldValidationException(Map<String, String> errors) {
        super("Validation failed");
        this.errors = Collections.unmodifiableMap(new LinkedHashMap<>(errors));
    }

    /** Field name to message. */
    public Map<String, String> getErrors() {
        return errors;
    }
}
