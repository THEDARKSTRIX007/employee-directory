package com.example.directory.employee;

import java.time.LocalDate;

public record EmployeeResponse(
        Long id,
        String employeeId,
        String firstName,
        String lastName,
        String fullName,
        String email,
        String department,
        LocalDate dateOfJoining,
        EmployeeStatus status,
        Long version
) {

    static EmployeeResponse from(Employee e) {
        return new EmployeeResponse(
                e.getId(),
                e.getEmployeeId(),
                e.getFirstName(),
                e.getLastName(),
                e.fullName(),
                e.getEmail(),
                e.getDepartment(),
                e.getDateOfJoining(),
                e.getStatus(),
                e.getVersion()
        );
    }
}
