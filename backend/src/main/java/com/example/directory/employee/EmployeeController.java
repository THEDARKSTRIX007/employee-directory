package com.example.directory.employee;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api")
@Tag(name = "Employees")
public class EmployeeController {

    private final EmployeeService service;

    public EmployeeController(EmployeeService service) {
        this.service = service;
    }

    @Operation(summary = "List employees", description = "All filters are optional. Search matches first, last or full name and email, case-insensitively.")
    @GetMapping("/employees")
    public List<EmployeeResponse> list(@RequestParam(required = false) String search,
                                       @RequestParam(required = false) String department,
                                       @RequestParam(required = false) EmployeeStatus status) {
        return service.list(search, department, status);
    }

    @Operation(summary = "Get one employee")
    @GetMapping("/employees/{id}")
    public EmployeeResponse get(@PathVariable Long id) {
        return service.get(id);
    }

    @Operation(summary = "Create an employee", description = "400 for invalid fields, 409 if the employee ID or email is already in use.")
    @PostMapping("/employees")
    public ResponseEntity<EmployeeResponse> create(@Valid @RequestBody EmployeeRequest request) {
        EmployeeResponse created = service.create(request);
        var location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @Operation(summary = "Update an employee", description = "Send the version you loaded; 409 if someone else saved changes since then.")
    @PutMapping("/employees/{id}")
    public EmployeeResponse update(@PathVariable Long id, @Valid @RequestBody EmployeeRequest request) {
        return service.update(id, request);
    }

    @Operation(summary = "Deactivate an employee", description = "Soft delete: sets status to INACTIVE and keeps the record. Calling it again is harmless.")
    @PatchMapping("/employees/{id}/deactivate")
    public EmployeeResponse deactivate(@PathVariable Long id) {
        return service.deactivate(id);
    }

    @Operation(summary = "List allowed departments")
    @GetMapping("/departments")
    public List<String> departments() {
        return Departments.ALL;
    }
}
