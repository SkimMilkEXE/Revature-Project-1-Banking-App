package com.revature.dao;

import com.revature.model.AccountNote;
import com.revature.model.AccountNoteFilter;
import com.revature.model.NoteResolution;

import java.util.List;

/**
 * Stores and searches employee-authored account notes.
 */
public interface AccountNoteDao {

    /**
     * Creates a note and returns it with its generated document id.
     */
    AccountNote create(AccountNote note);

    /**
     * Lists an account's notes, newest first.
     */
    List<AccountNote> findByAccountIdNewestFirst(int accountId);

    /**
     * Applies every populated filter field as an AND condition; results are newest first.
     * At least one filter field must be provided.
     */
    List<AccountNote> findByFilter(AccountNoteFilter filter);

    /**
     * Returns unique account ids that have an open suspicious-activity flag.
     */
    List<Integer> findAccountsWithOpenSuspiciousFlags();

    /**
     * Resolves an open suspicious flag without changing its note text.
     *
     * @return false if the note does not exist or is not currently open
     */
    boolean resolveSuspiciousFlag(String noteId, NoteResolution resolution);
}
