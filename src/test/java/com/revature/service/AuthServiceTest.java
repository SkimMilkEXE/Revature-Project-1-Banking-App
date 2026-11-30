package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.revature.dao.fake.FakeCustomerDao;
import com.revature.dao.fake.FakeEmployeeDao;
import com.revature.exception.DuplicateException;
import com.revature.exception.UnauthorizedException;
import com.revature.exception.ValidationException;
import com.revature.model.Customer;
import com.revature.model.LoggedInUser;
import com.revature.model.Role;
import com.revature.security.PasswordHasher;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AuthServiceTest {

    private FakeCustomerDao customers;
    private FakeEmployeeDao employees;
    private AuthService auth;

    @BeforeEach
    void setUp() {
        customers = new FakeCustomerDao();
        employees = new FakeEmployeeDao();
        auth = new AuthService(customers, employees);
    }

    private Customer registerJane() {
        return auth.register("JaneD", "secret123", "Jane", "Doe", "Jane@Example.com", "");
    }

    @Test
    void registerSavesCustomerWithHashedPasswordAndNormalizedFields() {
        Customer saved = registerJane();

        assertEquals(1, saved.getCustomerId());
        assertEquals("janed", saved.getUsername());
        assertEquals("jane@example.com", saved.getEmail());
        assertNull(saved.getPhone());
        assertNotEquals("secret123", saved.getPasswordHash());
        assertTrue(PasswordHasher.verify("secret123", saved.getPasswordHash()));
    }

    @Test
    void registerRejectsTakenUsernameIgnoringCase() {
        registerJane();

        DuplicateException e = assertThrows(DuplicateException.class,
                () -> auth.register("janed", "secret123", "Other", "Person", "other@example.com", null));
        assertEquals("That username is already taken.", e.getMessage());
    }

    @Test
    void registerRejectsTakenEmail() {
        registerJane();

        assertThrows(DuplicateException.class,
                () -> auth.register("someone", "secret123", "Other", "Person", "jane@example.com", null));
    }

    @Test
    void registerRejectsInvalidInput() {
        assertThrows(ValidationException.class, () -> auth.register("ab", "secret123", "A", "B", "a@b.co", null));
        assertThrows(ValidationException.class, () -> auth.register("user1", "short1", "A", "B", "a@b.co", null));
        assertThrows(ValidationException.class, () -> auth.register("user1", "noDigitsHere", "A", "B", "a@b.co", null));
        assertThrows(ValidationException.class, () -> auth.register("user1", "secret123", " ", "B", "a@b.co", null));
        assertThrows(ValidationException.class, () -> auth.register("user1", "secret123", "A", "B", "not-an-email", null));
        assertThrows(ValidationException.class, () -> auth.register("user1", "secret123", "A", "B", "a@b.co", "call me"));
    }

    @Test
    void customerCanLogInAfterRegistering() {
        Customer saved = registerJane();

        LoggedInUser user = auth.loginCustomer(" JANED ", "secret123");

        assertEquals(saved.getCustomerId(), user.userId());
        assertEquals(Role.CUSTOMER, user.role());
    }

    @Test
    void wrongPasswordAndUnknownUserGetTheSameMessage() {
        registerJane();

        UnauthorizedException wrongPassword = assertThrows(UnauthorizedException.class,
                () -> auth.loginCustomer("janed", "wrong123"));
        UnauthorizedException unknownUser = assertThrows(UnauthorizedException.class,
                () -> auth.loginCustomer("nobody", "secret123"));
        assertEquals(wrongPassword.getMessage(), unknownUser.getMessage());
    }

    @Test
    void employeeLogsInWithEmployeeRole() {
        employees.add("mlee", PasswordHasher.hash("Employee123!"), "Maria", "Lee");

        LoggedInUser user = auth.loginEmployee("mlee", "Employee123!");

        assertEquals(Role.EMPLOYEE, user.role());
        assertTrue(user.isEmployee());
    }

    @Test
    void customerCredentialsDoNotWorkForEmployeeLogin() {
        registerJane();

        assertThrows(UnauthorizedException.class, () -> auth.loginEmployee("janed", "secret123"));
    }
}
