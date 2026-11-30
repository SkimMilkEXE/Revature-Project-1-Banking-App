package com.revature.service;

import com.revature.dao.CustomerDao;
import com.revature.exception.NotFoundException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.security.PasswordHasher;

import java.util.List;

/**
 * Customer profiles (US-03) and employee customer search (US-20).
 */
public class CustomerService {

    private final CustomerDao customerDao;

    public CustomerService(CustomerDao customerDao) {
        this.customerDao = customerDao;
    }

    public Customer getProfile(LoggedInUser user) {
        if (user.isEmployee()) {
            throw new UnauthorizedException("Only customers have a profile.");
        }
        return customerDao.findById(user.userId()).orElseThrow(() -> new NotFoundException("Customer", user.userId()));
    }

    /**
     * Updates name, email and phone, using the same rules as registration. Username cannot change.
     */
    public Customer updateProfile(LoggedInUser user, String firstName, String lastName, String email, String phone) {
        Customer customer = getProfile(user);
        customer.setFirstName(AuthService.validName(firstName, "First name"));
        customer.setLastName(AuthService.validName(lastName, "Last name"));
        customer.setEmail(AuthService.validEmail(email));
        customer.setPhone(AuthService.validPhone(phone));
        customerDao.update(customer);
        return customer;
    }

    public void changePassword(LoggedInUser user, String currentPassword, String newPassword) {
        Customer customer = getProfile(user);
        if (!PasswordHasher.verify(currentPassword, customer.getPasswordHash())) {
            throw new UnauthorizedException("Current password is incorrect.");
        }
        customer.setPasswordHash(PasswordHasher.hash(AuthService.validPassword(newPassword)));
        customerDao.update(customer);
    }

    /**
     * Finds customers by username, first name or last name (US-20). Employee only.
     */
    public List<Customer> searchCustomers(LoggedInUser user, String text) {
        user.requireEmployee();
        if (text == null || text.isBlank()) {
            throw new ValidationException("Enter part of a name or username to search for.");
        }
        return customerDao.searchByName(text.trim());
    }
}
