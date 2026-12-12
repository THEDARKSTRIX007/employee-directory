package com.example.directory.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * The one error shape every endpoint returns.
 *
 * Example:
 * { "status": 409, "error": "Conflict", "message": "Some values are already in use",
 *   "fieldErrors": { "email": "Email a@b.com is already in use" }, "timestamp": "..." }
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        int status,
        String error,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
}
