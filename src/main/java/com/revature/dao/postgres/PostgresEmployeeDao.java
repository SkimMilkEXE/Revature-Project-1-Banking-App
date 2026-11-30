package com.revature.dao.postgres;

import com.revature.config.SQLConnectionFactory;
import com.revature.dao.EmployeeDao;
import com.revature.exception.DataAccessException;
import com.revature.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.Optional;

public class PostgresEmployeeDao implements EmployeeDao {

    @Override
    public Optional<Employee> findById(int employeeId) {
        return findOne("SELECT * FROM employees WHERE employee_id = ?", employeeId);
    }

    @Override
    public Optional<Employee> findByUsername(String username) {
        return findOne("SELECT * FROM employees WHERE username = ?", username);
    }

    private Optional<Employee> findOne(String sql, Object key) {
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, key);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load employee " + key, e);
        }
    }

    private static Employee map(ResultSet rs) throws SQLException {
        Employee employee = new Employee();
        employee.setEmployeeId(rs.getInt("employee_id"));
        employee.setUsername(rs.getString("username"));
        employee.setPasswordHash(rs.getString("password_hash"));
        employee.setFirstName(rs.getString("first_name"));
        employee.setLastName(rs.getString("last_name"));
        employee.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return employee;
    }
}
