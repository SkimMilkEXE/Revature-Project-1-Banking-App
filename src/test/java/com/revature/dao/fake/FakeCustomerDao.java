package com.revature.dao.fake;

import com.revature.dao.CustomerDao;
import com.revature.exception.DuplicateException;
import com.revature.model.Customer;

import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * In-memory CustomerDao for service tests. Enforces the same unique username and email rules as the
 * customers table, and throws the same exceptions PostgresErrors produces.
 */
public class FakeCustomerDao implements CustomerDao {

    private final Map<Integer, Customer> customers = new LinkedHashMap<>();
    private int nextId = 1;

    @Override
    public Customer create(Customer customer) {
        checkUnique(customer);
        customer.setCustomerId(nextId++);
        customer.setCreatedAt(OffsetDateTime.now());
        customers.put(customer.getCustomerId(), customer);
        return customer;
    }

    @Override
    public Optional<Customer> findById(int customerId) {
        return Optional.ofNullable(customers.get(customerId));
    }

    @Override
    public Optional<Customer> findByUsername(String username) {
        return customers.values().stream().filter(c -> c.getUsername().equals(username)).findFirst();
    }

    @Override
    public List<Customer> searchByName(String text) {
        String needle = text.toLowerCase();
        List<Customer> matches = new ArrayList<>();
        for (Customer c : customers.values()) {
            if (c.getUsername().toLowerCase().contains(needle)
                    || c.getFirstName().toLowerCase().contains(needle)
                    || c.getLastName().toLowerCase().contains(needle)) {
                matches.add(c);
            }
        }
        matches.sort(Comparator.comparing(Customer::getLastName).thenComparing(Customer::getFirstName));
        return matches;
    }

    @Override
    public boolean update(Customer customer) {
        if (!customers.containsKey(customer.getCustomerId())) {
            return false;
        }
        checkUnique(customer);
        customers.put(customer.getCustomerId(), customer);
        return true;
    }

    private void checkUnique(Customer customer) {
        for (Customer other : customers.values()) {
            if (other.getCustomerId() == customer.getCustomerId()) {
                continue;
            }
            if (other.getUsername().equals(customer.getUsername())) {
                throw new DuplicateException("That username is already taken.");
            }
            if (other.getEmail().equals(customer.getEmail())) {
                throw new DuplicateException("That email is already registered.");
            }
        }
    }
}
