package com.revature.dao.fake;

import com.revature.dao.AccountNoteDao;
import com.revature.exception.DataAccessException;
import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.FlagStatus;
import com.revature.model.NoteCategory;
import com.revature.model.NoteResolution;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

/**
 * In-memory AccountNoteDao for service tests. Call {@link #failWrites} to make writes throw
 * DataAccessException, as if MongoDB were down (US-41).
 */
public class FakeAccountNoteDao implements AccountNoteDao {

    private final List<AccountNote> notes = new ArrayList<>();
    private int nextId = 1;
    private boolean failWrites;

    public void failWrites(boolean fail) {
        failWrites = fail;
    }

    /** Every note saved so far, oldest first. */
    public List<AccountNote> all() {
        return notes;
    }

    @Override
    public AccountNote create(AccountNote note) {
        checkWritable();
        if (note.getCategory() == NoteCategory.SUSPICIOUS_ACTIVITY && note.getFlagStatus() == null) {
            note.setFlagStatus(FlagStatus.OPEN);
        }
        note.setId(String.valueOf(nextId++));
        notes.add(note);
        return note;
    }

    @Override
    public List<AccountNote> findByAccountIdNewestFirst(int accountId) {
        return newestFirst(n -> n.getAccountId() == accountId);
    }

    @Override
    public List<AccountNote> findByFilter(AccountNoteFilter f) {
        if (f.getAccountId() == null && f.getCategory() == null && f.getEmployeeId() == null
                && f.getFrom() == null && f.getTo() == null) {
            throw new IllegalArgumentException("At least one account note filter is required.");
        }
        return newestFirst(n -> (f.getAccountId() == null || n.getAccountId() == f.getAccountId())
                && (f.getCategory() == null || n.getCategory() == f.getCategory())
                && (f.getEmployeeId() == null || n.getEmployeeId() == f.getEmployeeId())
                && (f.getFrom() == null || !n.getCreatedAt().isBefore(f.getFrom()))
                && (f.getTo() == null || !n.getCreatedAt().isAfter(f.getTo())));
    }

    @Override
    public List<Integer> findAccountsWithOpenSuspiciousFlags() {
        return notes.stream()
                .filter(FakeAccountNoteDao::isOpenFlag)
                .map(AccountNote::getAccountId)
                .distinct()
                .toList();
    }

    @Override
    public boolean resolveSuspiciousFlag(String noteId, NoteResolution resolution) {
        checkWritable();
        for (AccountNote note : notes) {
            if (note.getId().equals(noteId) && isOpenFlag(note)) {
                note.setFlagStatus(FlagStatus.RESOLVED);
                note.setResolution(resolution);
                return true;
            }
        }
        return false;
    }

    private static boolean isOpenFlag(AccountNote note) {
        return note.getCategory() == NoteCategory.SUSPICIOUS_ACTIVITY && note.getFlagStatus() == FlagStatus.OPEN;
    }

    private void checkWritable() {
        if (failWrites) {
            throw new DataAccessException("Could not save account note.");
        }
    }

    // Later-saved notes win ties when two notes share a timestamp.
    private List<AccountNote> newestFirst(Predicate<AccountNote> match) {
        return notes.stream()
                .filter(match)
                .sorted(Comparator.comparing(AccountNote::getCreatedAt)
                        .thenComparing(notes::indexOf)
                        .reversed())
                .toList();
    }
}
