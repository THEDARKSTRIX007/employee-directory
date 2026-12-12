package com.example.directory.common;

import com.fasterxml.jackson.databind.JsonMappingException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Turns every failure into the same {@link ApiError} JSON so the frontend has one format to handle. */
@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> handleValidation(MethodArgumentNotValidException ex) {
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        ex.getBindingResult().getFieldErrors()
                .forEach(fe -> fieldErrors.putIfAbsent(fe.getField(), fe.getDefaultMessage()));
        return build(HttpStatus.BAD_REQUEST, "Please fix the highlighted fields", fieldErrors);
    }

    @ExceptionHandler(InvalidValueException.class)
    ResponseEntity<ApiError> handleInvalidValue(InvalidValueException ex) {
        return build(HttpStatus.BAD_REQUEST, "Please fix the highlighted fields",
                Map.of(ex.getField(), ex.getMessage()));
    }

    /** Unparseable JSON, a bad date like 2025-02-30, or a status that isn't ACTIVE/INACTIVE. */
    @ExceptionHandler(HttpMessageNotReadableException.class)
    ResponseEntity<ApiError> handleUnreadable(HttpMessageNotReadableException ex) {
        if (ex.getCause() instanceof JsonMappingException jme && !jme.getPath().isEmpty()) {
            String field = jme.getPath().get(jme.getPath().size() - 1).getFieldName();
            String message = switch (String.valueOf(field)) {
                case "dateOfJoining" -> "Date of joining must be a valid date (YYYY-MM-DD)";
                case "status" -> "Status must be ACTIVE or INACTIVE";
                default -> "Invalid value for " + field;
            };
            return build(HttpStatus.BAD_REQUEST, message, Map.of(String.valueOf(field), message));
        }
        return build(HttpStatus.BAD_REQUEST, "Request body is missing or is not valid JSON", Map.of());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ResponseEntity<ApiError> handleTypeMismatch(MethodArgumentTypeMismatchException ex) {
        return build(HttpStatus.BAD_REQUEST, "Invalid value for parameter '" + ex.getName() + "'", Map.of());
    }

    @ExceptionHandler(DuplicateValueException.class)
    ResponseEntity<ApiError> handleDuplicate(DuplicateValueException ex) {
        return build(HttpStatus.CONFLICT, "DUPLICATE_VALUE", ex.getMessage(), ex.getFieldErrors());
    }

    @ExceptionHandler(StaleUpdateException.class)
    ResponseEntity<ApiError> handleStale(StaleUpdateException ex) {
        return build(HttpStatus.CONFLICT, "STALE_VERSION", ex.getMessage(), Map.of());
    }

    /** Two updates to the same row committed at the same moment; Hibernate's @Version caught it. */
    @ExceptionHandler(ObjectOptimisticLockingFailureException.class)
    ResponseEntity<ApiError> handleOptimisticLock(ObjectOptimisticLockingFailureException ex) {
        return handleStale(new StaleUpdateException());
    }

    /**
     * Last line of defence: two requests passed the service's uniqueness check at the same
     * moment and the database's unique constraint rejected the second one.
     */
    @ExceptionHandler(DataIntegrityViolationException.class)
    ResponseEntity<ApiError> handleIntegrity(DataIntegrityViolationException ex) {
        String detail = String.valueOf(ex.getMostSpecificCause().getMessage()).toLowerCase(Locale.ROOT);
        Map<String, String> fieldErrors = new LinkedHashMap<>();
        if (detail.contains("uk_employee_email")) {
            fieldErrors.put("email", "Email is already in use");
        } else if (detail.contains("uk_employee_employee_id")) {
            fieldErrors.put("employeeId", "Employee ID is already in use");
        }
        return build(HttpStatus.CONFLICT, "DUPLICATE_VALUE", "Some values are already in use", fieldErrors);
    }

    @ExceptionHandler(NotFoundException.class)
    ResponseEntity<ApiError> handleNotFound(NotFoundException ex) {
        return build(HttpStatus.NOT_FOUND, ex.getMessage(), Map.of());
    }

    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> handleUnexpected(Exception ex) {
        // Spring's own HTTP errors (unknown URL, wrong method, wrong content type) keep their status.
        if (ex instanceof ErrorResponse springError) {
            HttpStatus status = HttpStatus.valueOf(springError.getStatusCode().value());
            return build(status, status.getReasonPhrase(), Map.of());
        }
        log.error("Unexpected error", ex);
        return build(HttpStatus.INTERNAL_SERVER_ERROR, "Something went wrong. Please try again.", Map.of());
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String message, Map<String, String> fieldErrors) {
        return build(status, null, message, fieldErrors);
    }

    private ResponseEntity<ApiError> build(HttpStatus status, String code, String message,
                                           Map<String, String> fieldErrors) {
        return ResponseEntity.status(status).body(
                new ApiError(status.value(), status.getReasonPhrase(), code, message, fieldErrors, Instant.now()));
    }
}
