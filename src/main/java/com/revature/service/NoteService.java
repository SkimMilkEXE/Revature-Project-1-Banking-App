package com.revature.service;

import com.revature.dao.AccountNoteDao;
import com.revature.exception.NotFoundException;
import com.revature.exception.ValidationException;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.ActivityAction;
import com.revature.model.ActivityLogEntry;
import com.revature.model.FlagStatus;
import com.revature.model.LoggedInUser;
import com.revature.model.NoteCategory;
import com.revature.model.NoteResolution;

import java.time.OffsetDateTime;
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
        AccountNote note = createNote(user, accountId, category, text, transactionId, tags);
        ActivityLogEntry entry = ActivityLogService.entry(ActivityAction.CREATE_NOTE, accountId,
                "Added a " + category + " note.");
        entry.setTransactionId(transactionId);
        activityLog.record(user, entry);
        return note;
    }

    /**
     * Adds a SUSPICIOUS_ACTIVITY note with an OPEN flag (US-29).
     *
     * @param transactionId optional related transaction, or null
     */
    public AccountNote flagSuspicious(LoggedInUser user, int accountId, String text, Integer transactionId) {
        return addNote(user, accountId, NoteCategory.SUSPICIOUS_ACTIVITY, text, transactionId, null);
    }

    /**
     * Lists an account's notes, newest first (US-30).
     */
    public List<AccountNote> getNotes(LoggedInUser user, int accountId) {
        user.requireEmployee();
        accounts.find(accountId);
        return noteDao.findByAccountIdNewestFirst(accountId);
    }

    /**
     * Filters by account, category, author or date range, newest first (US-31). At least one field must be set.
     */
    public List<AccountNote> searchNotes(LoggedInUser user, AccountNoteFilter filter) {
        user.requireEmployee();
        if (filter == null || (filter.getAccountId() == null && filter.getCategory() == null
                && filter.getEmployeeId() == null && filter.getFrom() == null && filter.getTo() == null)) {
            throw new ValidationException("Choose at least one filter.");
        }
        ActivityLogService.requireDateOrder(filter.getFrom(), filter.getTo());
        return noteDao.findByFilter(filter);
    }

    /**
     * Account ids with an open suspicious-activity flag (US-32).
     */
    public List<Integer> getAccountsWithOpenFlags(LoggedInUser user) {
        user.requireEmployee();
        return noteDao.findAccountsWithOpenSuspiciousFlags();
    }

    /**
     * Resolves an open flag on the account without changing the original note, and logs RESOLVE_FLAG (US-33).
     */
    public void resolveFlag(LoggedInUser user, int accountId, String noteId, String resolutionText) {
        user.requireEmployee();
        String text = requireText(resolutionText, "Please explain how the flag was resolved.");
        boolean open = getNotes(user, accountId).stream()
                .anyMatch(n -> n.getId().equals(noteId) && n.getFlagStatus() == FlagStatus.OPEN);
        if (!open) {
            throw new NotFoundException("Account " + accountId + " has no open flag with note id " + noteId + ".");
        }

        NoteResolution resolution = new NoteResolution();
        resolution.setResolvedAt(OffsetDateTime.now());
        resolution.setResolvedByEmployeeId(user.userId());
        resolution.setResolutionNote(text);
        if (!noteDao.resolveSuspiciousFlag(noteId, resolution)) {
            // Another employee resolved it between the check and the update.
            throw new NotFoundException("That flag was already resolved.");
        }
        activityLog.record(user, ActivityLogService.entry(ActivityAction.RESOLVE_FLAG, accountId,
                "Resolved the flag on note " + noteId + "."));
    }

    /**
     * Saves a note without logging CREATE_NOTE. EmployeeService uses this and logs its own action instead.
     */
    AccountNote createNote(LoggedInUser user, int accountId, NoteCategory category, String text,
                           Integer transactionId, List<String> tags) {
        user.requireEmployee();
        if (category == null) {
            throw new ValidationException("Please choose a note category.");
        }
        String noteText = requireText(text, "The note can't be empty.");
        if (transactionId != null && transactionId <= 0) {
            throw new ValidationException("Transaction id must be greater than zero.");
        }
        accounts.find(accountId);

        AccountNote note = new AccountNote();
        note.setAccountId(accountId);
        note.setEmployeeId(user.userId());
        note.setCategory(category);
        note.setNote(noteText);
        note.setCreatedAt(OffsetDateTime.now());
        note.setTransactionId(transactionId);
        note.setTags(tags == null ? List.of()
                : tags.stream().filter(t -> t != null && !t.isBlank()).map(String::trim).distinct().toList());
        return noteDao.create(note);
    }

    private static String requireText(String text, String message) {
        if (text == null || text.isBlank()) {
            throw new ValidationException(message);
        }
        return text.trim();
    }
}
