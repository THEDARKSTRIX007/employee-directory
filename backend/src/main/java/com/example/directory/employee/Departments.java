package com.example.directory.employee;

import java.util.List;

/**
 * The fixed list of departments an employee can belong to.
 *
 * A fixed list keeps the department filter clean (no "Engineering" vs "engineering "
 * duplicates). In a real system this would be its own table that admins manage.
 */
public final class Departments {

    public static final List<String> ALL = List.of(
            "Engineering",
            "Finance",
            "Human Resources",
            "Marketing",
            "Operations",
            "Sales"
    );

    private Departments() {
    }

    public static boolean isValid(String department) {
        return department != null && ALL.contains(department);
    }
}
