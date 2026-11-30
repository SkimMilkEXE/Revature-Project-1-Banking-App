package com.revature.model;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

import com.revature.exception.UnauthorizedException;
import org.junit.jupiter.api.Test;

class LoggedInUserTest {

    @Test
    void customerIsBlockedFromEmployeeOnlyOperations() {
        LoggedInUser customer = new LoggedInUser(1, Role.CUSTOMER);

        assertThrows(UnauthorizedException.class, customer::requireEmployee);
    }

    @Test
    void employeePassesEmployeeCheck() {
        LoggedInUser employee = new LoggedInUser(1, Role.EMPLOYEE);

        assertDoesNotThrow(employee::requireEmployee);
    }

    @Test
    void roleIsRequired() {
        assertThrows(NullPointerException.class, () -> new LoggedInUser(1, null));
    }
}
