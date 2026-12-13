package com.wildfire.model;

/**
 * System roles for Wildfire users.
 *
 * <p>Kept as a simple enum so new roles can be added in one place.
 * Values are persisted as strings ({@code EnumType.STRING}) for readability
 * and to avoid ordinal-shift issues when the enum evolves.
 */
public enum Role {
    ADMIN,
    FOREST_OFFICER,
    REPORTER,
    MONITORING_OFFICER
}
