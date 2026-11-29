package com.revature.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

/**
 * One money movement on one account. A transfer is stored as two of these:
 * TRANSFER_OUT on the sending account and TRANSFER_IN on the receiving one.
 */
public class Transaction {

    private int transactionId;
    private int accountId;
    private TransactionType transactionType;
    private BigDecimal amount;
    private BigDecimal balanceAfter;
    private Integer relatedAccountId;
    private Integer initiatedByEmployeeId;
    private String description;
    private OffsetDateTime createdAt;

    public int getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(int transactionId) {
        this.transactionId = transactionId;
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public TransactionType getTransactionType() {
        return transactionType;
    }

    public void setTransactionType(TransactionType transactionType) {
        this.transactionType = transactionType;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getBalanceAfter() {
        return balanceAfter;
    }

    public void setBalanceAfter(BigDecimal balanceAfter) {
        this.balanceAfter = balanceAfter;
    }

    /**
     * The other account in a transfer, or null for deposits and withdrawals.
     */
    public Integer getRelatedAccountId() {
        return relatedAccountId;
    }

    public void setRelatedAccountId(Integer relatedAccountId) {
        this.relatedAccountId = relatedAccountId;
    }

    /**
     * The employee who performed it (a wire transfer), or null if the customer did.
     */
    public Integer getInitiatedByEmployeeId() {
        return initiatedByEmployeeId;
    }

    public void setInitiatedByEmployeeId(Integer initiatedByEmployeeId) {
        this.initiatedByEmployeeId = initiatedByEmployeeId;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
