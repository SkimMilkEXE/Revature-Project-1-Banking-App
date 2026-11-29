package com.revature.dao;

import com.revature.model.Employee;

import java.util.Optional;

/**
 * Loads employees. Employees are added directly in the database, so there is no create method.
 */
public interface EmployeeDao {

    Optional<Employee> findById(int employeeId);

    Optional<Employee> findByUsername(String username);
}
