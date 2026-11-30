package com.revature.service;

import com.revature.dao.AccountNoteDao;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;

import java.util.List;

/**
 * Employee notes on accounts (US-27 to US-34). Employee only; customers never see notes (US-34).
 * Notes are never edited or deleted; flags are resolved by adding a resolution (US-33).
 */
public class NoteService {

    private final AccountNoteDao noteDao;
    private final AccountService accounts;
    private final ActivityLogService activityLog;

    public NoteService(AccountNoteDao noteDao, AccountService accounts, ActivityLogService activityLog) {
        this.noteDao = noteDao;
        this.accounts = accounts;
        this.activityLog = activityLog;
    }

    /**
     * Adds a note and logs CREATE_NOTE (US-27, US-28, US-35).
     *
     * @param transactionId optional related transaction, or null
     * @param tags          optional, may be null or empty
     */
    public AccountNote addNote(LoggedInUser user, int accountId, NoteCategory category, String text,
                               Integer transactionId, List<String> tags) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Adds a SUSPICIOUS_ACTIVITY note with an OPEN flag (US-29).
     *
     * @param transactionId optional related transaction, or null
     */
    public AccountNote flagSuspicious(LoggedInUser user, int accountId, String text, Integer transactionId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Lists an account's notes, newest first (US-30).
     */
    public List<AccountNote> getNotes(LoggedInUser user, int accountId) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Filters by account, category, author or date range, newest first (US-31). At least one field must be set.
     */
    public List<AccountNote> searchNotes(LoggedInUser user, AccountNoteFilter filter) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Account ids with an open suspicious-activity flag (US-32).
     */
    public List<Integer> getAccountsWithOpenFlags(LoggedInUser user) {
        throw new UnsupportedOperationException("Not implemented yet");
    }

    /**
     * Resolves an open flag without changing the original note, and logs RESOLVE_FLAG (US-33).
     */
    public void resolveFlag(LoggedInUser user, String noteId, String resolutionText) {
        throw new UnsupportedOperationException("Not implemented yet");
    }
}
