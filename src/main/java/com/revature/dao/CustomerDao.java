package com.revature.dao;

import com.revature.model.Customer;

import java.util.List;
import java.util.Optional;

/**
 * Stores and loads customers.
 */
public interface CustomerDao {

    /**
     * Saves a new customer and fills in its generated id and creation time.
     */
    Customer create(Customer customer);

    Optional<Customer> findById(int customerId);

    Optional<Customer> findByUsername(String username);

    /**
     * Searches username, first name and last name, ignoring case.
     */
    List<Customer> searchByName(String text);

    /**
     * Saves the customer's name, email, phone and password hash.
     *
     * @return false if no customer has that id
     */
    boolean update(Customer customer);
}
