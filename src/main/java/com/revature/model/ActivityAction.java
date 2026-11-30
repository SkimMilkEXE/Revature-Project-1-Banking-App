package com.revature.model;

/**
 * Employee actions that are logged automatically (US-35). Stored in
 * {@link ActivityLogEntry#getActionType()} as the enum name.
 */
public enum ActivityAction {
    VIEW_CUSTOMER_ACCOUNTS,
    WIRE_TRANSFER,
    FREEZE_ACCOUNT,
    UNFREEZE_ACCOUNT,
    CREATE_NOTE,
    RESOLVE_FLAG
}
