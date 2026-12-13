package com.wildfire.model;

/**
 * Lifecycle status of a user account.
 *
 * <p>Persisted as a string for clarity and safe schema evolution.
 */
public enum AccountStatus {
    ACTIVE,
    INACTIVE,
    SUSPENDED
}
