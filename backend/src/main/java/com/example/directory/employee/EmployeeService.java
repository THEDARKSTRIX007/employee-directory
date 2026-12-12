package com.example.directory.employee;

import com.example.directory.common.DuplicateValueException;
import com.example.directory.common.InvalidValueException;
import com.example.directory.common.NotFoundException;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class EmployeeService {

    private final EmployeeRepository repository;

    public EmployeeService(EmployeeRepository repository) {
        this.repository = repository;
    }

    @Transactional(readOnly = true)
    public List<EmployeeResponse> list(String search, String department, EmployeeStatus status) {
        Specification<Employee> spec = Specification
                .where(EmployeeSpecifications.matchesSearch(search))
                .and(EmployeeSpecifications.inDepartment(department))
                .and(EmployeeSpecifications.hasStatus(status));

        return repository.findAll(spec, Sort.by("employeeId")).stream()
                .map(EmployeeResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public EmployeeResponse get(Long id) {
        return EmployeeResponse.from(find(id));
    }

    @Transactional
    public EmployeeResponse create(EmployeeRequest request) {
        Employee employee = new Employee();
        apply(employee, request);
        checkUnique(employee, null);
        return EmployeeResponse.from(repository.saveAndFlush(employee));
    }

    @Transactional
    public EmployeeResponse update(Long id, EmployeeRequest request) {
        Employee employee = find(id);
        apply(employee, request);
        checkUnique(employee, id);
        return EmployeeResponse.from(repository.saveAndFlush(employee));
    }

    /** Soft delete: the record stays, only the status changes. Calling it twice is harmless. */
    @Transactional
    public EmployeeResponse deactivate(Long id) {
        Employee employee = find(id);
        employee.setStatus(EmployeeStatus.INACTIVE);
        return EmployeeResponse.from(repository.saveAndFlush(employee));
    }

    private Employee find(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Employee " + id + " was not found"));
    }

    /** Copies the request onto the entity, normalising values so uniqueness is case-insensitive. */
    private void apply(Employee employee, EmployeeRequest request) {
        String department = request.department().trim();
        if (!Departments.isValid(department)) {
            throw new InvalidValueException("department",
                    "Department must be one of: " + String.join(", ", Departments.ALL));
        }
        employee.setEmployeeId(request.employeeId().trim().toUpperCase(Locale.ROOT));
        employee.setFirstName(request.firstName().trim());
        employee.setLastName(request.lastName().trim());
        employee.setEmail(request.email().trim().toLowerCase(Locale.ROOT));
        employee.setDepartment(department);
        employee.setDateOfJoining(request.dateOfJoining());
        employee.setStatus(request.status());
    }

    /**
     * Checks both unique fields and reports every clash at once, so the form can show
     * all problems together. The database constraints remain the final safeguard if two
     * requests race (see GlobalExceptionHandler).
     */
    private void checkUnique(Employee employee, Long currentId) {
        Map<String, String> clashes = new LinkedHashMap<>();
        boolean idTaken = currentId == null
                ? repository.existsByEmployeeId(employee.getEmployeeId())
                : repository.existsByEmployeeIdAndIdNot(employee.getEmployeeId(), currentId);
        boolean emailTaken = currentId == null
                ? repository.existsByEmail(employee.getEmail())
                : repository.existsByEmailAndIdNot(employee.getEmail(), currentId);

        if (idTaken) {
            clashes.put("employeeId", "Employee ID " + employee.getEmployeeId() + " is already in use");
        }
        if (emailTaken) {
            clashes.put("email", "Email " + employee.getEmail() + " is already in use");
        }
        if (!clashes.isEmpty()) {
            throw new DuplicateValueException(clashes);
        }
    }
}
