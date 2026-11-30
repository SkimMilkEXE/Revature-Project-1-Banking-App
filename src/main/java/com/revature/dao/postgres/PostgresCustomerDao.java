package com.revature.dao.postgres;

import com.revature.config.SQLConnectionFactory;
import com.revature.dao.CustomerDao;
import com.revature.exception.DataAccessException;
import com.revature.model.Customer;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class PostgresCustomerDao implements CustomerDao {

    @Override
    public Customer create(Customer customer) {
        String sql = "INSERT INTO customers (username, password_hash, first_name, last_name, email, phone) "
                + "VALUES (?, ?, ?, ?, ?, ?) RETURNING customer_id, created_at";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer.getUsername());
            statement.setString(2, customer.getPasswordHash());
            statement.setString(3, customer.getFirstName());
            statement.setString(4, customer.getLastName());
            statement.setString(5, customer.getEmail());
            statement.setString(6, customer.getPhone());
            try (ResultSet rs = statement.executeQuery()) {
                rs.next();
                customer.setCustomerId(rs.getInt("customer_id"));
                customer.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
                return customer;
            }
        } catch (SQLException e) {
            throw PostgresErrors.translate(e, "Could not create customer " + customer.getUsername());
        }
    }

    @Override
    public Optional<Customer> findById(int customerId) {
        return findOne("SELECT * FROM customers WHERE customer_id = ?", customerId);
    }

    @Override
    public Optional<Customer> findByUsername(String username) {
        return findOne("SELECT * FROM customers WHERE username = ?", username);
    }

    @Override
    public List<Customer> searchByName(String text) {
        String sql = "SELECT * FROM customers "
                + "WHERE username ILIKE ? OR first_name ILIKE ? OR last_name ILIKE ? "
                + "ORDER BY last_name, first_name";
        String pattern = "%" + text + "%";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, pattern);
            statement.setString(2, pattern);
            statement.setString(3, pattern);
            try (ResultSet rs = statement.executeQuery()) {
                List<Customer> customers = new ArrayList<>();
                while (rs.next()) {
                    customers.add(map(rs));
                }
                return customers;
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not search customers", e);
        }
    }

    @Override
    public boolean update(Customer customer) {
        String sql = "UPDATE customers SET password_hash = ?, first_name = ?, last_name = ?, email = ?, phone = ? "
                + "WHERE customer_id = ?";
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, customer.getPasswordHash());
            statement.setString(2, customer.getFirstName());
            statement.setString(3, customer.getLastName());
            statement.setString(4, customer.getEmail());
            statement.setString(5, customer.getPhone());
            statement.setInt(6, customer.getCustomerId());
            return statement.executeUpdate() == 1;
        } catch (SQLException e) {
            throw PostgresErrors.translate(e, "Could not update customer " + customer.getCustomerId());
        }
    }

    private Optional<Customer> findOne(String sql, Object key) {
        try (Connection connection = SQLConnectionFactory.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setObject(1, key);
            try (ResultSet rs = statement.executeQuery()) {
                return rs.next() ? Optional.of(map(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DataAccessException("Could not load customer " + key, e);
        }
    }

    private static Customer map(ResultSet rs) throws SQLException {
        Customer customer = new Customer();
        customer.setCustomerId(rs.getInt("customer_id"));
        customer.setUsername(rs.getString("username"));
        customer.setPasswordHash(rs.getString("password_hash"));
        customer.setFirstName(rs.getString("first_name"));
        customer.setLastName(rs.getString("last_name"));
        customer.setEmail(rs.getString("email"));
        customer.setPhone(rs.getString("phone"));
        customer.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return customer;
    }
}
