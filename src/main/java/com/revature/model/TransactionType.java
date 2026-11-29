package com.revature.model;

/**
 * Kinds of money movement. Names match the values allowed by the transactions table.
 */
public enum TransactionType {
    DEPOSIT,
    WITHDRAWAL,
    TRANSFER_IN,
    TRANSFER_OUT
}
