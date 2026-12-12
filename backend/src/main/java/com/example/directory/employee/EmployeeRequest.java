package com.example.directory.employee;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Body for creating or updating an employee. Bean Validation covers the field-level
 * rules (after trimming); uniqueness and the department list are checked in {@link EmployeeService}.
 */
public record EmployeeRequest(

        @NotBlank(message = "Employee ID is required")
        @Pattern(regexp = "^([A-Za-z0-9-]{3,20})?$",
                message = "Employee ID must be 3-20 letters, digits or hyphens")
        String employeeId,

        @NotBlank(message = "First name is required")
        @Size(max = 100, message = "First name must be at most 100 characters")
        String firstName,

        @NotBlank(message = "Last name is required")
        @Size(max = 100, message = "Last name must be at most 100 characters")
        String lastName,

        @NotBlank(message = "Email is required")
        @Email(regexp = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", message = "Email must be a valid email address")
        @Size(max = 254, message = "Email must be at most 254 characters")
        String email,

        @NotBlank(message = "Department is required")
        String department,

        @NotNull(message = "Date of joining is required")
        LocalDate dateOfJoining,

        @NotNull(message = "Status is required")
        EmployeeStatus status,

        /** The version the client loaded. Ignored on create, required on update. */
        Long version
) {

    /** Trim surrounding whitespace before validation, so " a@b.com " is accepted as "a@b.com". */
    public EmployeeRequest {
        employeeId = trim(employeeId);
        firstName = trim(firstName);
        lastName = trim(lastName);
        email = trim(email);
        department = trim(department);
    }

    private static String trim(String value) {
        return value == null ? null : value.trim();
    }
}
