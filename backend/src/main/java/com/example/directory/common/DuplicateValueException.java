package com.example.directory.common;

import java.util.Map;

/** A unique field (employee ID or email) is already taken. Maps to 409 Conflict. */
public class DuplicateValueException extends RuntimeException {

    private final Map<String, String> fieldErrors;

    public DuplicateValueException(Map<String, String> fieldErrors) {
        super("Some values are already in use");
        this.fieldErrors = Map.copyOf(fieldErrors);
    }

    public Map<String, String> getFieldErrors() {
        return fieldErrors;
    }
}
