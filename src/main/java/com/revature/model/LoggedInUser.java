package com.revature.model;

import com.revature.exception.UnauthorizedException;

import java.util.Objects;

/**
 * The user behind the current console session. AuthService creates it at login, and every
 * service method takes it so it can check the role and account ownership.
 *
 * @param userId the customer id or employee id, depending on the role
 */
public record LoggedInUser(int userId, Role role) {

    public LoggedInUser {
        Objects.requireNonNull(role, "role");
    }

    public boolean isEmployee() {
        return role == Role.EMPLOYEE;
    }

    /**
     * Call first in every employee-only operation (US-21).
     *
     * @throws UnauthorizedException if this user is not an employee
     */
    public void requireEmployee() {
        if (!isEmployee()) {
            throw new UnauthorizedException("Only bank employees can do that.");
        }
    }
}
