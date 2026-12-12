package com.example.directory.employee;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.hasSize;
import static org.hamcrest.Matchers.is;
import static org.hamcrest.Matchers.not;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * End-to-end tests through the HTTP layer, against H2 with the real Flyway migrations
 * and seed data (10 employees, EMP001-EMP010). Each test rolls back, so they don't
 * affect each other.
 */
@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class EmployeeApiTest {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper json;

    @Autowired
    private EmployeeRepository repository;

    private Map<String, Object> validEmployee() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("employeeId", "EMP100");
        body.put("firstName", "Neha");
        body.put("lastName", "Kapoor");
        body.put("email", "neha.kapoor@example.com");
        body.put("department", "Marketing");
        body.put("dateOfJoining", "2025-10-01");
        body.put("status", "ACTIVE");
        return body;
    }

    private ResultActions postEmployee(Map<String, Object> body) throws Exception {
        return mvc.perform(post("/api/employees")
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private ResultActions putEmployee(long id, Map<String, Object> body) throws Exception {
        return mvc.perform(put("/api/employees/{id}", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(body)));
    }

    private long idOf(String employeeId) {
        return repository.findAll().stream()
                .filter(e -> e.getEmployeeId().equals(employeeId))
                .findFirst().orElseThrow().getId();
    }

    @Nested
    @DisplayName("Create")
    class Create {

        @Test
        void createsEmployeeAndNormalisesValues() throws Exception {
            var body = validEmployee();
            body.put("employeeId", " emp100 ");
            body.put("email", " Neha.Kapoor@Example.com ");

            postEmployee(body)
                    .andExpect(status().isCreated())
                    .andExpect(header().exists("Location"))
                    .andExpect(jsonPath("$.employeeId").value("EMP100"))
                    .andExpect(jsonPath("$.email").value("neha.kapoor@example.com"))
                    .andExpect(jsonPath("$.fullName").value("Neha Kapoor"))
                    .andExpect(jsonPath("$.status").value("ACTIVE"));
        }

        @Test
        void rejectsDuplicateEmployeeId() throws Exception {
            var body = validEmployee();
            body.put("employeeId", "emp001"); // seeded as EMP001; check is case-insensitive

            postEmployee(body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("DUPLICATE_VALUE"))
                    .andExpect(jsonPath("$.fieldErrors.employeeId").value("Employee ID EMP001 is already in use"));
        }

        @Test
        void rejectsDuplicateEmailIgnoringCase() throws Exception {
            var body = validEmployee();
            body.put("email", "AARAV.SHARMA@example.com"); // seeded in lower case

            postEmployee(body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        void reportsBothDuplicatesAtOnce() throws Exception {
            var body = validEmployee();
            body.put("employeeId", "EMP002");
            body.put("email", "diya.patel@example.com");

            postEmployee(body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.fieldErrors.employeeId").exists())
                    .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        void rejectsInvalidEmailFormat() throws Exception {
            var body = validEmployee();
            body.put("email", "not-an-email");

            postEmployee(body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.email").value("Email must be a valid email address"));
        }

        @Test
        void listsEveryMissingRequiredField() throws Exception {
            postEmployee(Map.of())
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.employeeId").value("Employee ID is required"))
                    .andExpect(jsonPath("$.fieldErrors.firstName").value("First name is required"))
                    .andExpect(jsonPath("$.fieldErrors.lastName").value("Last name is required"))
                    .andExpect(jsonPath("$.fieldErrors.email").value("Email is required"))
                    .andExpect(jsonPath("$.fieldErrors.department").value("Department is required"))
                    .andExpect(jsonPath("$.fieldErrors.dateOfJoining").value("Date of joining is required"))
                    .andExpect(jsonPath("$.fieldErrors.status").value("Status is required"));
        }

        @Test
        void rejectsUnknownDepartment() throws Exception {
            var body = validEmployee();
            body.put("department", "Space Program");

            postEmployee(body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.department").exists());
        }

        @Test
        void rejectsImpossibleDate() throws Exception {
            var body = validEmployee();
            body.put("dateOfJoining", "2025-02-30");

            postEmployee(body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.dateOfJoining")
                            .value("Date of joining must be a valid date (YYYY-MM-DD)"));
        }

        @Test
        void rejectsUnknownStatus() throws Exception {
            var body = validEmployee();
            body.put("status", "ON_LEAVE");

            postEmployee(body)
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.status").value("Status must be ACTIVE or INACTIVE"));
        }
    }

    @Nested
    @DisplayName("Update")
    class Update {

        @Test
        void updatesEmployeeKeepingItsOwnEmailAndId() throws Exception {
            long id = idOf("EMP001");
            var body = validEmployee();
            body.put("employeeId", "EMP001");
            body.put("email", "aarav.sharma@example.com");
            body.put("department", "Operations");
            body.put("version", 0);

            putEmployee(id, body)
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.department").value("Operations"))
                    .andExpect(jsonPath("$.firstName").value("Neha"));
        }

        @Test
        void rejectsTakingAnotherEmployeesEmail() throws Exception {
            long id = idOf("EMP001");
            var body = validEmployee();
            body.put("employeeId", "EMP001");
            body.put("email", "diya.patel@example.com"); // belongs to EMP002
            body.put("version", 0);

            putEmployee(id, body)
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.fieldErrors.email").exists());
        }

        @Test
        void returns404ForUnknownEmployee() throws Exception {
            var body = validEmployee();
            body.put("version", 0);
            putEmployee(999_999, body)
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.message").value("Employee 999999 was not found"));
        }
    }

    @Nested
    @DisplayName("Concurrent edits (optimistic locking)")
    class ConcurrentEdits {

        private Map<String, Object> editOf(String employeeId, String email, Object version) {
            var body = validEmployee();
            body.put("employeeId", employeeId);
            body.put("email", email);
            body.put("version", version);
            return body;
        }

        @Test
        void eachSaveIncrementsTheVersion() throws Exception {
            long id = idOf("EMP001");
            putEmployee(id, editOf("EMP001", "aarav.sharma@example.com", 0))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.version").value(1));
        }

        @Test
        void saveFromAnOutdatedCopyIsRejected() throws Exception {
            long id = idOf("EMP001");
            // First person saves: version 0 -> 1.
            putEmployee(id, editOf("EMP001", "aarav.sharma@example.com", 0)).andExpect(status().isOk());

            // Second person still has the form open at version 0.
            putEmployee(id, editOf("EMP001", "aarav.sharma@example.com", 0))
                    .andExpect(status().isConflict())
                    .andExpect(jsonPath("$.code").value("STALE_VERSION"));
        }

        @Test
        void updateWithoutVersionIsRejected() throws Exception {
            long id = idOf("EMP001");
            putEmployee(id, editOf("EMP001", "aarav.sharma@example.com", null))
                    .andExpect(status().isBadRequest())
                    .andExpect(jsonPath("$.fieldErrors.version").exists());
        }

        @Test
        void createIgnoresVersion() throws Exception {
            var body = validEmployee();
            body.put("version", 42);
            postEmployee(body)
                    .andExpect(status().isCreated())
                    .andExpect(jsonPath("$.version").value(0));
        }
    }

    @Nested
    @DisplayName("Deactivate")
    class Deactivate {

        @Test
        void deactivationKeepsTheRecord() throws Exception {
            long id = idOf("EMP002");
            long countBefore = repository.count();

            mvc.perform(patch("/api/employees/{id}/deactivate", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("INACTIVE"));

            assertThat(repository.count()).isEqualTo(countBefore);
            assertThat(repository.findById(id)).get()
                    .extracting(Employee::getStatus).isEqualTo(EmployeeStatus.INACTIVE);
        }

        @Test
        void deactivatingTwiceIsHarmless() throws Exception {
            long id = idOf("EMP003"); // already INACTIVE in seed data

            mvc.perform(patch("/api/employees/{id}/deactivate", id))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.status").value("INACTIVE"));
        }

        @Test
        void returns404ForUnknownEmployee() throws Exception {
            mvc.perform(patch("/api/employees/{id}/deactivate", 999_999))
                    .andExpect(status().isNotFound());
        }
    }

    @Nested
    @DisplayName("List, search and filter")
    class ListEmployees {

        @Test
        void listsAllSeededEmployeesSortedByEmployeeId() throws Exception {
            mvc.perform(get("/api/employees"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(10)))
                    .andExpect(jsonPath("$[0].employeeId").value("EMP001"));
        }

        @Test
        void searchesByFullNameCaseInsensitively() throws Exception {
            mvc.perform(get("/api/employees").param("search", "aarav SHARMA"))
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].employeeId").value("EMP001"));
        }

        @Test
        void searchesByEmail() throws Exception {
            mvc.perform(get("/api/employees").param("search", "ishita.reddy@"))
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].employeeId").value("EMP006"));
        }

        @Test
        void filtersByDepartment() throws Exception {
            mvc.perform(get("/api/employees").param("department", "Finance"))
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].department", everyItem(is("Finance"))));
        }

        @Test
        void combinesSearchAndDepartment() throws Exception {
            mvc.perform(get("/api/employees").param("search", "a").param("department", "Sales"))
                    .andExpect(jsonPath("$[*].department", everyItem(is("Sales"))))
                    .andExpect(jsonPath("$[*].employeeId", hasItem("EMP008")));
        }

        @Test
        void filtersByStatus() throws Exception {
            mvc.perform(get("/api/employees").param("status", "INACTIVE"))
                    .andExpect(jsonPath("$", hasSize(2)))
                    .andExpect(jsonPath("$[*].status", everyItem(is("INACTIVE"))));
        }

        @Test
        void returnsEmptyListWhenNothingMatches() throws Exception {
            mvc.perform(get("/api/employees").param("search", "zzz-nobody"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        void treatsPercentAsLiteralText() throws Exception {
            mvc.perform(get("/api/employees").param("search", "%"))
                    .andExpect(jsonPath("$", hasSize(0)));
        }

        @Test
        void deactivatedEmployeesStillAppearInTheList() throws Exception {
            long id = idOf("EMP004");
            mvc.perform(patch("/api/employees/{id}/deactivate", id)).andExpect(status().isOk());

            mvc.perform(get("/api/employees").param("search", "ananya"))
                    .andExpect(jsonPath("$", hasSize(1)))
                    .andExpect(jsonPath("$[0].status").value("INACTIVE"));
        }

        @Test
        void exposesDepartmentList() throws Exception {
            mvc.perform(get("/api/departments"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$", hasItem("Engineering")))
                    .andExpect(jsonPath("$", not(hasItem("Space Program"))));
        }
    }

    @Test
    @DisplayName("The database itself rejects a duplicate email if the service check is bypassed")
    void databaseConstraintIsTheFinalSafeguard() {
        Employee clash = new Employee();
        clash.setEmployeeId("EMP200");
        clash.setFirstName("Race");
        clash.setLastName("Condition");
        clash.setEmail("aarav.sharma@example.com"); // already used by EMP001
        clash.setDepartment("Engineering");
        clash.setDateOfJoining(LocalDate.of(2025, 1, 1));
        clash.setStatus(EmployeeStatus.ACTIVE);

        assertThatThrownBy(() -> repository.saveAndFlush(clash))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
