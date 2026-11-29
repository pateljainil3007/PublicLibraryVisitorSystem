package com.library.publicmanager.data.model;

import java.util.Locale;

/**
 * Staff role and authorization state stored on {@code users/{uid}.role}.
 */
public enum UserRole {
    ADMIN("admin", "Admin", "ADMIN"),
    STAFF("staff", "Staff", "STAFF"),
    PENDING("pending", "Pending Approval", "PENDING"),
    REVOKED("revoked", "Access Revoked", "REVOKED");

    private final String value;
    private final String label;
    private final String badgeText;

    UserRole(String value, String label, String badgeText) {
        this.value = value;
        this.label = label;
        this.badgeText = badgeText;
    }

    public String getValue() {
        return value;
    }

    public String getLabel() {
        return label;
    }

    public String getBadgeText() {
        return badgeText;
    }

    public boolean isAuthorized() {
        return this == ADMIN || this == STAFF;
    }

    public static UserRole fromValue(String rawValue) {
        if (rawValue == null) {
            return PENDING;
        }
        String normalized = rawValue.trim().toLowerCase(Locale.ROOT);
        for (UserRole role : values()) {
            if (role.value.equals(normalized)) {
                return role;
            }
        }
        return PENDING;
    }
}
