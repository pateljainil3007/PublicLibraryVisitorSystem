package com.library.publicmanager.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

/**
 * Represents a library staff or administrator account in the {@code staffAccounts} collection.
 */
public class StaffAccount {

    public static final String ROLE_ADMIN = "admin";
    public static final String ROLE_STAFF = "staff";

    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REVOKED = "revoked";
    public static final String STATUS_REJECTED = "rejected";

    private String uid;
    private String displayName;
    private String email;
    private String role;
    private String status;
    private String reviewedByUid;
    private String reviewedByEmail;
    private String reviewNote;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private Timestamp reviewedAt;

    public StaffAccount() {
        // Required empty constructor for Firestore deserialization.
    }

    public StaffAccount(
            String uid,
            String displayName,
            String email,
            String role,
            String status) {
        this.uid = uid;
        this.displayName = displayName;
        this.email = email;
        this.role = role;
        this.status = status;
    }

    public String getUid() {
        return uid;
    }

    public void setUid(String uid) {
        this.uid = uid;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getRole() {
        return role;
    }

    public void setRole(String role) {
        this.role = role;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getReviewedByUid() {
        return reviewedByUid;
    }

    public void setReviewedByUid(String reviewedByUid) {
        this.reviewedByUid = reviewedByUid;
    }

    public String getReviewedByEmail() {
        return reviewedByEmail;
    }

    public void setReviewedByEmail(String reviewedByEmail) {
        this.reviewedByEmail = reviewedByEmail;
    }

    public String getReviewNote() {
        return reviewNote;
    }

    public void setReviewNote(String reviewNote) {
        this.reviewNote = reviewNote;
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

    public Timestamp getReviewedAt() {
        return reviewedAt;
    }

    public void setReviewedAt(Timestamp reviewedAt) {
        this.reviewedAt = reviewedAt;
    }

    @Exclude
    public boolean isApproved() {
        return STATUS_APPROVED.equals(status);
    }

    @Exclude
    public boolean isAdmin() {
        return ROLE_ADMIN.equals(role) && isApproved();
    }
}
