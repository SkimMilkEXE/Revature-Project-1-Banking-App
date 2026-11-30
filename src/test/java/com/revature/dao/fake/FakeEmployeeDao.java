package com.revature.dao.fake;

import com.revature.dao.EmployeeDao;
import com.revature.model.Employee;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory EmployeeDao for service tests. Employees are seeded with {@link #add}, like the SQL seed script.
 */
public class FakeEmployeeDao implements EmployeeDao {

    private final Map<Integer, Employee> employees = new LinkedHashMap<>();
    private int nextId = 1;

    public Employee add(String username, String passwordHash, String firstName, String lastName) {
        Employee employee = new Employee();
        employee.setEmployeeId(nextId++);
        employee.setUsername(username);
        employee.setPasswordHash(passwordHash);
        employee.setFirstName(firstName);
        employee.setLastName(lastName);
        employees.put(employee.getEmployeeId(), employee);
        return employee;
    }

    @Override
    public Optional<Employee> findById(int employeeId) {
        return Optional.ofNullable(employees.get(employeeId));
    }

    @Override
    public Optional<Employee> findByUsername(String username) {
        return employees.values().stream().filter(e -> e.getUsername().equals(username)).findFirst();
    }
}
