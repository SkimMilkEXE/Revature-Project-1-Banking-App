package com.revature.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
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

class CustomerServiceTest {

    private static final LoggedInUser EMPLOYEE = new LoggedInUser(1, Role.EMPLOYEE);

    private FakeCustomerDao customerDao;
    private CustomerService service;
    private LoggedInUser jane;

    @BeforeEach
    void setUp() {
        customerDao = new FakeCustomerDao();
        AuthService auth = new AuthService(customerDao, new FakeEmployeeDao());
        auth.register("janed", "secret123", "Jane", "Doe", "jane@example.com", null);
        auth.register("bobs", "secret123", "Bob", "Smith", "bob@example.com", null);
        jane = auth.loginCustomer("janed", "secret123");
        service = new CustomerService(customerDao);
    }

    @Test
    void updateProfileValidatesAndSaves() {
        Customer updated = service.updateProfile(jane, "Janet", "Doe", "JANET@example.com", "555-0199");

        assertEquals("Janet", updated.getFirstName());
        assertEquals("janet@example.com", updated.getEmail());
        assertThrows(ValidationException.class, () -> service.updateProfile(jane, "", "Doe", "a@b.co", null));
    }

    @Test
    void updateProfileRejectsAnotherCustomersEmail() {
        assertThrows(DuplicateException.class,
                () -> service.updateProfile(jane, "Jane", "Doe", "bob@example.com", null));
    }

    @Test
    void changePasswordRequiresCurrentPassword() {
        assertThrows(UnauthorizedException.class, () -> service.changePassword(jane, "wrong123", "newpass456"));

        service.changePassword(jane, "secret123", "newpass456");
        assertTrue(PasswordHasher.verify("newpass456", service.getProfile(jane).getPasswordHash()));
    }

    @Test
    void onlyEmployeesCanSearchCustomers() {
        assertThrows(UnauthorizedException.class, () -> service.searchCustomers(jane, "smith"));

        assertEquals("bobs", service.searchCustomers(EMPLOYEE, "smith").get(0).getUsername());
        assertThrows(ValidationException.class, () -> service.searchCustomers(EMPLOYEE, " "));
    }
}
