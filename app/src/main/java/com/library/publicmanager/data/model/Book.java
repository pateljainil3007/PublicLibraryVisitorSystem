package com.library.publicmanager.data.model;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentId;
import com.google.firebase.firestore.Exclude;

/**
 * Represents a book record in the {@code books} Firestore collection.
 */
public class Book {

    @DocumentId
    private String id;
    private String title;
    private String titleNormalized;
    private String author;
    private String authorNormalized;
    private String isbnOrCatalog;
    private String isbnNormalized;
    private String category;
    private Integer publicationYear;
    private int totalCopies;
    private int availableCopies;
    private double purchasePrice;
    private boolean archived;
    private boolean sampleData;
    private Timestamp createdAt;
    private Timestamp updatedAt;
    private String createdByUid;
    private String updatedByUid;

    public Book() {
        // Required empty constructor for Firestore deserialization.
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getTitleNormalized() {
        return titleNormalized;
    }

    public void setTitleNormalized(String titleNormalized) {
        this.titleNormalized = titleNormalized;
    }

    public String getAuthor() {
        return author;
    }

    public void setAuthor(String author) {
        this.author = author;
    }

    public String getAuthorNormalized() {
        return authorNormalized;
    }

    public void setAuthorNormalized(String authorNormalized) {
        this.authorNormalized = authorNormalized;
    }

    public String getIsbnOrCatalog() {
        return isbnOrCatalog;
    }

    public void setIsbnOrCatalog(String isbnOrCatalog) {
        this.isbnOrCatalog = isbnOrCatalog;
    }

    public String getIsbnNormalized() {
        return isbnNormalized;
    }

    public void setIsbnNormalized(String isbnNormalized) {
        this.isbnNormalized = isbnNormalized;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getPublicationYear() {
        return publicationYear;
    }

    public void setPublicationYear(Integer publicationYear) {
        this.publicationYear = publicationYear;
    }

    public int getTotalCopies() {
        return totalCopies;
    }

    public void setTotalCopies(int totalCopies) {
        this.totalCopies = totalCopies;
    }

    public int getAvailableCopies() {
        return availableCopies;
    }

    public void setAvailableCopies(int availableCopies) {
        this.availableCopies = availableCopies;
    }

    @Exclude
    public int getBorrowedCopies() {
        return Math.max(0, totalCopies - availableCopies);
    }

    public double getPurchasePrice() {
        return purchasePrice;
    }

    public void setPurchasePrice(double purchasePrice) {
        this.purchasePrice = purchasePrice;
    }

    public boolean isArchived() {
        return archived;
    }

    public void setArchived(boolean archived) {
        this.archived = archived;
    }

    public boolean isSampleData() {
        return sampleData;
    }

    public void setSampleData(boolean sampleData) {
        this.sampleData = sampleData;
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

    public String getCreatedByUid() {
        return createdByUid;
    }

    public void setCreatedByUid(String createdByUid) {
        this.createdByUid = createdByUid;
    }

    public String getUpdatedByUid() {
        return updatedByUid;
    }

    public void setUpdatedByUid(String updatedByUid) {
        this.updatedByUid = updatedByUid;
    }
}
