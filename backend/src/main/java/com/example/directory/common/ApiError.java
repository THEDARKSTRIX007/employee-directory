package com.example.directory.common;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.time.Instant;
import java.util.Map;

/**
 * The one error shape every endpoint returns.
 *
 * Example:
 * { "status": 409, "error": "Conflict", "code": "DUPLICATE_VALUE", "message": "Some values are already in use",
 *   "fieldErrors": { "email": "Email a@b.com is already in use" }, "timestamp": "..." }
 */
@JsonInclude(JsonInclude.Include.NON_EMPTY)
public record ApiError(
        int status,
        String error,
        /** Machine-readable reason the frontend can branch on, e.g. STALE_VERSION. */
        String code,
        String message,
        Map<String, String> fieldErrors,
        Instant timestamp
) {
}
