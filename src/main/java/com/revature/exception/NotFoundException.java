package com.revature.exception;

/**
 * Thrown when a requested record (customer, employee, account, transaction, note) does not exist.
 */
public class NotFoundException extends BankingException {

    public NotFoundException(String message) {
        super(message);
    }

    /**
     * Builds a standard message, for example "Account 42 was not found."
     *
     * @param recordType what was looked up, such as "Account" or "Customer"
     */
    public NotFoundException(String recordType, Object id) {
        super(recordType + " " + id + " was not found.");
    }
}
