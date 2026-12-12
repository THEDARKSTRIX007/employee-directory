package com.example.directory.employee;

import org.springframework.data.jpa.domain.Specification;

/**
 * Builds the WHERE clause for the list endpoint. Each filter is optional, and a
 * blank filter adds no condition. Specifications avoid the "is null" tricks that
 * a single JPQL query would need for optional parameters.
 */
final class EmployeeSpecifications {

    private EmployeeSpecifications() {
    }

    /** Matches first name, last name, full name or email, case-insensitively. */
    static Specification<Employee> matchesSearch(String search) {
        if (search == null || search.isBlank()) {
            return null;
        }
        String pattern = "%" + escapeLike(search.trim().toLowerCase()) + "%";
        return (root, query, cb) -> {
            var fullName = cb.lower(cb.concat(cb.concat(root.get("firstName"), " "), root.get("lastName")));
            return cb.or(
                    cb.like(fullName, pattern, '\\'),
                    cb.like(cb.lower(root.get("email")), pattern, '\\')
            );
        };
    }

    static Specification<Employee> inDepartment(String department) {
        if (department == null || department.isBlank()) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("department"), department);
    }

    static Specification<Employee> hasStatus(EmployeeStatus status) {
        if (status == null) {
            return null;
        }
        return (root, query, cb) -> cb.equal(root.get("status"), status);
    }

    /** Stops a user's "%" or "_" from acting as a wildcard. */
    private static String escapeLike(String value) {
        return value.replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_");
    }
}
