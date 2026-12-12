package com.example.directory.common;

/** A field passed the basic checks but breaks a business rule. Maps to 400 Bad Request. */
public class InvalidValueException extends RuntimeException {

    private final String field;

    public InvalidValueException(String field, String message) {
        super(message);
        this.field = field;
    }

    public String getField() {
        return field;
    }
}
