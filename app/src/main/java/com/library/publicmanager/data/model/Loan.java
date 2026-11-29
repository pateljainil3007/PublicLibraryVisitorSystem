package com.library.publicmanager.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/**
 * Represents a book lending transaction in the {@code loans} Firestore collection.
 * Calendar dates are stored as ISO-8601 {@code yyyy-MM-dd} strings to avoid timezone drift.
 */
public class Loan {

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_RETURNED = "returned";

    @DocumentId
    private String id;
    private String visitorId;
    private String visitorNameSnapshot;
    private String visitorEmailSnapshot;
    private String bookId;
    private String bookTitleSnapshot;
    private String bookCatalogSnapshot;
    private double purchasePriceSnapshot;
    private double dailyOverdueRateSnapshot;
    private String checkoutDate;
    private String dueDate;
    private String returnDate;
    private String status;
    private String notes;
    private Double estimatedOverdueChargeAtReturn;
    private boolean sampleData;
    private String checkoutByUid;
    private String returnedByUid;
    private Timestamp createdAt;
    private Timestamp updatedAt;

    public Loan() {
        // Required empty constructor for Firestore deserialization.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getVisitorId() {
        return visitorId;
    }

    public void setVisitorId(String visitorId) {
        this.visitorId = visitorId;
    }

    public String getVisitorNameSnapshot() {
        return visitorNameSnapshot;
    }

    public void setVisitorNameSnapshot(String visitorNameSnapshot) {
        this.visitorNameSnapshot = visitorNameSnapshot;
    }

    public String getVisitorEmailSnapshot() {
        return visitorEmailSnapshot;
    }

    public void setVisitorEmailSnapshot(String visitorEmailSnapshot) {
        this.visitorEmailSnapshot = visitorEmailSnapshot;
    }

    public String getBookId() {
        return bookId;
    }

    public void setBookId(String bookId) {
        this.bookId = bookId;
    }

    public String getBookTitleSnapshot() {
        return bookTitleSnapshot;
    }

    public void setBookTitleSnapshot(String bookTitleSnapshot) {
        this.bookTitleSnapshot = bookTitleSnapshot;
    }

    public String getBookCatalogSnapshot() {
        return bookCatalogSnapshot;
    }

    public void setBookCatalogSnapshot(String bookCatalogSnapshot) {
        this.bookCatalogSnapshot = bookCatalogSnapshot;
    }

    public double getPurchasePriceSnapshot() {
        return purchasePriceSnapshot;
    }

    public void setPurchasePriceSnapshot(double purchasePriceSnapshot) {
        this.purchasePriceSnapshot = purchasePriceSnapshot;
    }

    public double getDailyOverdueRateSnapshot() {
        return dailyOverdueRateSnapshot;
    }

    public void setDailyOverdueRateSnapshot(double dailyOverdueRateSnapshot) {
        this.dailyOverdueRateSnapshot = dailyOverdueRateSnapshot;
    }

    public String getCheckoutDate() {
        return checkoutDate;
    }

    public void setCheckoutDate(String checkoutDate) {
        this.checkoutDate = checkoutDate;
    }

    public String getDueDate() {
        return dueDate;
    }

    public void setDueDate(String dueDate) {
        this.dueDate = dueDate;
    }

    public String getReturnDate() {
        return returnDate;
    }

    public void setReturnDate(String returnDate) {
        this.returnDate = returnDate;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public Double getEstimatedOverdueChargeAtReturn() {
        return estimatedOverdueChargeAtReturn;
    }

    public void setEstimatedOverdueChargeAtReturn(Double estimatedOverdueChargeAtReturn) {
        this.estimatedOverdueChargeAtReturn = estimatedOverdueChargeAtReturn;
    }

    public boolean isSampleData() {
        return sampleData;
    }

    public void setSampleData(boolean sampleData) {
        this.sampleData = sampleData;
    }

    public String getCheckoutByUid() {
        return checkoutByUid;
    }

    public void setCheckoutByUid(String checkoutByUid) {
        this.checkoutByUid = checkoutByUid;
    }

    public String getReturnedByUid() {
        return returnedByUid;
    }

    public void setReturnedByUid(String returnedByUid) {
        this.returnedByUid = returnedByUid;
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
    public boolean isActive() {
        return STATUS_ACTIVE.equals(status);
    }

    @Exclude
    public boolean isReturned() {
        return STATUS_RETURNED.equals(status);
    }
}
