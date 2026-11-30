package com.revature.service;

import com.revature.dao.CustomerDao;
import com.revature.dao.EmployeeDao;
import com.revature.exception.DuplicateException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import com.revature.security.PasswordHasher;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Registers customers and logs in customers and employees (US-01, US-02, US-04, US-19).
 */
public class AuthService {

    private static final Pattern USERNAME = Pattern.compile("[a-z0-9_]{3,50}");
    private static final Pattern EMAIL = Pattern.compile("[^@\\s]+@[^@\\s]+\\.[^@\\s]+");
    private static final Pattern PHONE = Pattern.compile("[0-9+()\\- ]{7,20}");
    private static final String BAD_LOGIN = "Invalid username or password.";

    private final CustomerDao customerDao;
    private final EmployeeDao employeeDao;

    public AuthService(CustomerDao customerDao, EmployeeDao employeeDao) {
        this.customerDao = customerDao;
        this.employeeDao = employeeDao;
    }

    /**
     * Creates a customer with a hashed password. Username and email are stored in lowercase.
     *
     * @param phone optional; null or blank means none
     * @return the saved customer, with its new id
     * @throws ValidationException if any field breaks a rule
     * @throws DuplicateException  if the username or email is taken
     */
    public Customer register(String username, String password, String firstName, String lastName,
                             String email, String phone) {
        Customer customer = new Customer();
        customer.setUsername(validUsername(username));
        customer.setPasswordHash(PasswordHasher.hash(validPassword(password)));
        customer.setFirstName(validName(firstName, "First name"));
        customer.setLastName(validName(lastName, "Last name"));
        customer.setEmail(validEmail(email));
        customer.setPhone(validPhone(phone));

        if (customerDao.findByUsername(customer.getUsername()).isPresent()) {
            throw new DuplicateException("That username is already taken.");
        }
        // A duplicate email is caught by the database's unique constraint (PostgresErrors).
        return customerDao.create(customer);
    }

    /**
     * @throws UnauthorizedException if the username or password is wrong
     */
    public LoggedInUser loginCustomer(String username, String password) {
        return customerDao.findByUsername(normalize(username))
                .filter(c -> PasswordHasher.verify(password, c.getPasswordHash()))
                .map(c -> new LoggedInUser(c.getCustomerId(), Role.CUSTOMER))
                .orElseThrow(() -> new UnauthorizedException(BAD_LOGIN));
    }

    /**
     * @throws UnauthorizedException if the username or password is wrong
     */
    public LoggedInUser loginEmployee(String username, String password) {
        return employeeDao.findByUsername(normalize(username))
                .filter(e -> PasswordHasher.verify(password, e.getPasswordHash()))
                .map(e -> new LoggedInUser(e.getEmployeeId(), Role.EMPLOYEE))
                .orElseThrow(() -> new UnauthorizedException(BAD_LOGIN));
    }

    // Package-private so CustomerService can apply the same rules when a profile is updated.

    static String validUsername(String username) {
        String value = normalize(username);
        if (!USERNAME.matcher(value).matches()) {
            throw new ValidationException("Username must be 3-50 letters, digits or underscores.");
        }
        return value;
    }

    static String validPassword(String password) {
        if (password == null || password.length() < 8
                || !password.matches(".*[A-Za-z].*") || !password.matches(".*\\d.*")) {
            throw new ValidationException("Password must be at least 8 characters and include a letter and a digit.");
        }
        return password;
    }

    static String validName(String name, String label) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty() || value.length() > 50) {
            throw new ValidationException(label + " is required and must be 50 characters or fewer.");
        }
        return value;
    }

    static String validEmail(String email) {
        String value = normalize(email);
        if (value.length() > 100 || !EMAIL.matcher(value).matches()) {
            throw new ValidationException("Please enter a valid email address.");
        }
        return value;
    }

    static String validPhone(String phone) {
        if (phone == null || phone.isBlank()) {
            return null;
        }
        String value = phone.trim();
        if (!PHONE.matcher(value).matches()) {
            throw new ValidationException("Phone number must be 7-20 digits, spaces, dashes, parentheses or +.");
        }
        return value;
    }

    private static String normalize(String text) {
        return text == null ? "" : text.trim().toLowerCase(Locale.ROOT);
    }
}
