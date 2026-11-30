package com.revature.model;

import java.time.OffsetDateTime;
import java.util.List;

/**
 * An employee-authored note referencing a PostgreSQL account.
 */
public class AccountNote {

    private String id;
    private int accountId;
    private int employeeId;
    private NoteCategory category;
    private String note;
    private OffsetDateTime createdAt;
    private Integer transactionId;
    private List<String> tags;
    private FlagStatus flagStatus;
    private NoteResolution resolution;

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public int getAccountId() {
        return accountId;
    }

    public void setAccountId(int accountId) {
        this.accountId = accountId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public NoteCategory getCategory() {
        return category;
    }

    public void setCategory(NoteCategory category) {
        this.category = category;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public Integer getTransactionId() {
        return transactionId;
    }

    public void setTransactionId(Integer transactionId) {
        this.transactionId = transactionId;
    }

    public List<String> getTags() {
        return tags;
    }

    public void setTags(List<String> tags) {
        this.tags = tags;
    }

    public FlagStatus getFlagStatus() {
        return flagStatus;
    }

    public void setFlagStatus(FlagStatus flagStatus) {
        this.flagStatus = flagStatus;
    }

    public NoteResolution getResolution() {
        return resolution;
    }

    public void setResolution(NoteResolution resolution) {
        this.resolution = resolution;
    }
}
