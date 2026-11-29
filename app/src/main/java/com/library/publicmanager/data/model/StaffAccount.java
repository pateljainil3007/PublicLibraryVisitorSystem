package com.library.publicmanager.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

/**
 * Represents a user/staff document in the {@code users} Firestore collection.
 */
public class StaffAccount {

    private String uid;
    private String email;
    private String displayName;
    private String role;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public StaffAccount() {
        // Required empty constructor for Firestore deserialization.
    }

    public StaffAccount(
            String uid,
            String displayName,
            String email,
            String role) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.role = role;
    }

    public StaffAccount(
            String uid,
            String displayName,
            String email,
            UserRole userRole) {
        this(uid, displayName, email, userRole != null ? userRole.getValue() : UserRole.PENDING.getValue());
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public Timestamp getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Timestamp createdAt) {
        this.createdAt = createdAt;
    }

    public Timestamp getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Timestamp updatedAt) {
        this.updatedAt = updatedAt;
    }

    @Exclude
    public UserRole getUserRole() {
        return UserRole.fromValue(role);
    }

    @Exclude
    public boolean isAuthorized() {
        return getUserRole().isAuthorized();
    }

    @Exclude
    public boolean isApproved() {
        return isAuthorized();
    }

    @Exclude
    public boolean isAdmin() {
        return getUserRole() == UserRole.ADMIN;
    }
}
