package com.library.publicmanager.data;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.FirebaseFirestoreException;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.InventoryRules;
import com.library.publicmanager.domain.LoanCalculator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Firestore repository for managing visitors, books, and lending/return transactions.
 */
public class LibraryRepository {

    public interface ListListener<T> {
        void onDataChanged(List<T> items);

        void onError(String message);
    }

    private final FirebaseFirestore firestore;

    public LibraryRepository() {
        this(FirebaseFirestore.getInstance());
    }

    public LibraryRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    // ---- Visitors ----

    public ListenerRegistration observeVisitors(ListListener<Visitor> listener) {
        return firestore.collection(FirestoreCollections.VISITORS)
                .orderBy("fullNameNormalized", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load visitors."));
                        return;
                    }
                    List<Visitor> visitors = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            Visitor v = doc.toObject(Visitor.class);
                            if (v != null) {
                                v.setId(doc.getId());
                                visitors.add(v);
                            }
                        }
                    }
                    listener.onDataChanged(visitors);
                });
    }

    public void getVisitorById(String visitorId, ResultCallback<Visitor> callback) {
        firestore.collection(FirestoreCollections.VISITORS)
                .document(visitorId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onError("Visitor record not found.");
                        return;
                    }
                    Visitor v = doc.toObject(Visitor.class);
                    if (v != null) {
                        v.setId(doc.getId());
                    }
                    callback.onSuccess(v);
                })
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Unable to load visitor details.")));
    }

    public void saveVisitor(Visitor visitor, String actingUid, ResultCallback<String> callback) {
        Timestamp now = Timestamp.now();
        boolean isNew = visitor.getId() == null || visitor.getId().trim().isEmpty();

        Map<String, Object> doc = new HashMap<>();
        doc.put("fullName", InputValidators.safeTrim(visitor.getFullName()));
        doc.put("fullNameNormalized", InputValidators.normalizeText(visitor.getFullName()));
        doc.put("phone", InputValidators.safeTrim(visitor.getPhone()));
        doc.put("phoneNormalized", InputValidators.normalizePhoneDigits(visitor.getPhone()));
        doc.put("dateOfBirth", InputValidators.safeTrim(visitor.getDateOfBirth()));
        doc.put("email", InputValidators.safeTrim(visitor.getEmail()));
        doc.put("emailNormalized", InputValidators.normalizeText(visitor.getEmail()));
        doc.put("address", InputValidators.safeTrim(visitor.getAddress()));
        doc.put("archived", visitor.isArchived());
        doc.put("sampleData", !isNew && visitor.isSampleData());
        doc.put("updatedAt", now);
        doc.put("updatedByUid", actingUid);

        if (isNew) {
            doc.put("createdAt", now);
            doc.put("createdByUid", actingUid);
            DocumentReference ref = firestore.collection(FirestoreCollections.VISITORS).document();
            ref.set(doc)
                    .addOnSuccessListener(unused -> callback.onSuccess(ref.getId()))
                    .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to register visitor.")));
        } else {
            firestore.collection(FirestoreCollections.VISITORS)
                    .document(visitor.getId())
                    .update(doc)
                    .addOnSuccessListener(unused -> callback.onSuccess(visitor.getId()))
                    .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to update visitor record.")));
        }
    }

    public void setVisitorArchived(
            Visitor visitor,
            boolean archive,
            String actingUid,
            ResultCallback<Void> callback) {
        if (archive) {
            firestore.collection(FirestoreCollections.LOANS)
                    .whereEqualTo("visitorId", visitor.getId())
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        int activeLoans = 0;
                        for (DocumentSnapshot d : querySnapshot.getDocuments()) {
                            Loan loan = d.toObject(Loan.class);
                            if (loan != null && loan.isActive()) {
                                activeLoans++;
                            }
                        }
                        String error = InventoryRules.validateArchiveVisitor(visitor, activeLoans);
                        if (error != null) {
                            callback.onError(error);
                            return;
                        }
                        applyVisitorArchiveUpdate(visitor.getId(), true, actingUid, callback);
                    })
                    .addOnFailureListener(e ->
                            callback.onError(ErrorMapper.map(e, "Could not verify active loans for visitor.")));
        } else {
            applyVisitorArchiveUpdate(visitor.getId(), false, actingUid, callback);
        }
    }

    private void applyVisitorArchiveUpdate(
            String visitorId,
            boolean archive,
            String actingUid,
            ResultCallback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("archived", archive);
        updates.put("updatedAt", Timestamp.now());
        updates.put("updatedByUid", actingUid);
        firestore.collection(FirestoreCollections.VISITORS)
                .document(visitorId)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to update visitor archive status.")));
    }

    // ---- Books ----

    public ListenerRegistration observeBooks(ListListener<Book> listener) {
        return firestore.collection(FirestoreCollections.BOOKS)
                .orderBy("titleNormalized", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load book catalog."));
                        return;
                    }
                    List<Book> books = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            Book book = doc.toObject(Book.class);
                            if (book != null) {
                                book.setId(doc.getId());
                                books.add(book);
                            }
                        }
                    }
                    listener.onDataChanged(books);
                });
    }

    public void getBookById(String bookId, ResultCallback<Book> callback) {
        firestore.collection(FirestoreCollections.BOOKS)
                .document(bookId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onError("Book record not found.");
                        return;
                    }
                    Book book = doc.toObject(Book.class);
                    if (book != null) {
                        book.setId(doc.getId());
                    }
                    callback.onSuccess(book);
                })
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Unable to load book details.")));
    }

    public void saveBook(Book book, String actingUid, ResultCallback<String> callback) {
        Timestamp now = Timestamp.now();
        boolean isNew = book.getId() == null || book.getId().trim().isEmpty();

        if (isNew) {
            Map<String, Object> doc = buildBookFields(book, actingUid, now, false);
            doc.put("totalCopies", book.getTotalCopies());
            doc.put("availableCopies", book.getAvailableCopies());
            doc.put("createdAt", now);
            doc.put("createdByUid", actingUid);
            DocumentReference ref = firestore.collection(FirestoreCollections.BOOKS).document();
            ref.set(doc)
                    .addOnSuccessListener(unused -> callback.onSuccess(ref.getId()))
                    .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to add book to catalog.")));
            return;
        }

        // Edit inside a transaction so concurrent checkouts/returns never corrupt copy counts.
        DocumentReference ref = firestore.collection(FirestoreCollections.BOOKS).document(book.getId());
        firestore.runTransaction(transaction -> {
            DocumentSnapshot snapshot = transaction.get(ref);
            if (!snapshot.exists()) {
                throw new FirebaseFirestoreException("Book record no longer exists.", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            Book existing = snapshot.toObject(Book.class);
            if (existing == null) {
                throw new FirebaseFirestoreException("Unable to read existing book inventory.", FirebaseFirestoreException.Code.DATA_LOSS);
            }
            int currentlyBorrowed = existing.getBorrowedCopies();
            int recalculatedAvailable = InventoryRules.computeAvailableCopiesAfterTotalChange(
                    book.getTotalCopies(),
                    currentlyBorrowed);

            Map<String, Object> updates = buildBookFields(book, actingUid, now, existing.isSampleData());
            updates.put("totalCopies", book.getTotalCopies());
            updates.put("availableCopies", recalculatedAvailable);
            transaction.update(ref, updates);
            return book.getId();
        }).addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to update book record.")));
    }

    private Map<String, Object> buildBookFields(Book book, String actingUid, Timestamp now, boolean preserveSampleFlag) {
        Map<String, Object> map = new HashMap<>();
        map.put("title", InputValidators.safeTrim(book.getTitle()));
        map.put("titleNormalized", InputValidators.normalizeText(book.getTitle()));
        map.put("author", InputValidators.safeTrim(book.getAuthor()));
        map.put("authorNormalized", InputValidators.normalizeText(book.getAuthor()));
        map.put("isbnOrCatalog", InputValidators.safeTrim(book.getIsbnOrCatalog()));
        map.put("isbnNormalized", InputValidators.normalizeText(book.getIsbnOrCatalog()));
        map.put("category", InputValidators.safeTrim(book.getCategory()));
        map.put("publicationYear", book.getPublicationYear());
        map.put("purchasePrice", book.getPurchasePrice());
        map.put("archived", book.isArchived());
        map.put("sampleData", preserveSampleFlag);
        map.put("updatedAt", now);
        map.put("updatedByUid", actingUid);
        return map;
    }

    public void setBookArchived(
            Book book,
            boolean archive,
            String actingUid,
            ResultCallback<Void> callback) {
        if (archive) {
            firestore.collection(FirestoreCollections.LOANS)
                    .whereEqualTo("bookId", book.getId())
                    .get()
                    .addOnSuccessListener(querySnapshot -> {
                        int activeLoans = 0;
                        for (DocumentSnapshot d : querySnapshot.getDocuments()) {
                            Loan loan = d.toObject(Loan.class);
                            if (loan != null && loan.isActive()) {
                                activeLoans++;
                            }
                        }
                        String error = InventoryRules.validateArchiveBook(book, activeLoans);
                        if (error != null) {
                            callback.onError(error);
                            return;
                        }
                        applyBookArchiveUpdate(book.getId(), true, actingUid, callback);
                    })
                    .addOnFailureListener(e ->
                            callback.onError(ErrorMapper.map(e, "Could not verify active loans for book.")));
        } else {
            applyBookArchiveUpdate(book.getId(), false, actingUid, callback);
        }
    }

    private void applyBookArchiveUpdate(
            String bookId,
            boolean archive,
            String actingUid,
            ResultCallback<Void> callback) {
        Map<String, Object> updates = new HashMap<>();
        updates.put("archived", archive);
        updates.put("updatedAt", Timestamp.now());
        updates.put("updatedByUid", actingUid);
        firestore.collection(FirestoreCollections.BOOKS)
                .document(bookId)
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to update book archive status.")));
    }

    // ---- Loans ----

    public ListenerRegistration observeLoans(ListListener<Loan> listener) {
        return firestore.collection(FirestoreCollections.LOANS)
                .orderBy("checkoutDate", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load loan history."));
                        return;
                    }
                    listener.onDataChanged(extractAndSortLoans(snapshot != null ? snapshot.getDocuments() : null));
                });
    }

    public ListenerRegistration observeLoansForVisitor(String visitorId, ListListener<Loan> listener) {
        return firestore.collection(FirestoreCollections.LOANS)
                .whereEqualTo("visitorId", visitorId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load visitor loan history."));
                        return;
                    }
                    listener.onDataChanged(extractAndSortLoans(snapshot != null ? snapshot.getDocuments() : null));
                });
    }

    public ListenerRegistration observeLoansForBook(String bookId, ListListener<Loan> listener) {
        return firestore.collection(FirestoreCollections.LOANS)
                .whereEqualTo("bookId", bookId)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load book loan history."));
                        return;
                    }
                    listener.onDataChanged(extractAndSortLoans(snapshot != null ? snapshot.getDocuments() : null));
                });
    }

    public void getLoanById(String loanId, ResultCallback<Loan> callback) {
        firestore.collection(FirestoreCollections.LOANS)
                .document(loanId)
                .get()
                .addOnSuccessListener(doc -> {
                    if (!doc.exists()) {
                        callback.onError("Loan record not found.");
                        return;
                    }
                    Loan loan = doc.toObject(Loan.class);
                    if (loan != null) {
                        loan.setId(doc.getId());
                    }
                    callback.onSuccess(loan);
                })
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Unable to load loan details.")));
    }

    /**
     * Atomically creates a loan and decrements the book's available copy count.
     */
    public void checkoutBook(
            String visitorId,
            String bookId,
            String checkoutDateIso,
            String dueDateIso,
            String notes,
            LendingConfig config,
            String actingUid,
            ResultCallback<String> callback) {
        DocumentReference visitorRef = firestore.collection(FirestoreCollections.VISITORS).document(visitorId);
        DocumentReference bookRef = firestore.collection(FirestoreCollections.BOOKS).document(bookId);
        DocumentReference loanRef = firestore.collection(FirestoreCollections.LOANS).document();

        double dailyRate = config != null ? config.getDailyOverdueRate() : LendingConfig.DEFAULT_DAILY_OVERDUE_RATE;

        firestore.runTransaction(transaction -> {
            DocumentSnapshot visitorSnap = transaction.get(visitorRef);
            DocumentSnapshot bookSnap = transaction.get(bookRef);

            if (!visitorSnap.exists()) {
                throw new FirebaseFirestoreException("Selected visitor record no longer exists.", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            if (!bookSnap.exists()) {
                throw new FirebaseFirestoreException("Selected book record no longer exists.", FirebaseFirestoreException.Code.NOT_FOUND);
            }

            Visitor visitor = visitorSnap.toObject(Visitor.class);
            Book book = bookSnap.toObject(Book.class);
            if (visitor != null) {
                visitor.setId(visitorSnap.getId());
            }
            if (book != null) {
                book.setId(bookSnap.getId());
            }

            String validationError = InventoryRules.validateCheckoutEligibility(visitor, book, checkoutDateIso, dueDateIso);
            if (validationError != null) {
                throw new FirebaseFirestoreException(validationError, FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            Timestamp now = Timestamp.now();
            Map<String, Object> bookUpdate = new HashMap<>();
            bookUpdate.put("availableCopies", book.getAvailableCopies() - 1);
            bookUpdate.put("updatedAt", now);
            bookUpdate.put("updatedByUid", actingUid);
            transaction.update(bookRef, bookUpdate);

            Map<String, Object> loanDoc = new HashMap<>();
            loanDoc.put("visitorId", visitorId);
            loanDoc.put("visitorNameSnapshot", visitor.getFullName());
            loanDoc.put("visitorEmailSnapshot", visitor.getEmail());
            loanDoc.put("bookId", bookId);
            loanDoc.put("bookTitleSnapshot", book.getTitle());
            loanDoc.put("bookCatalogSnapshot", book.getIsbnOrCatalog());
            loanDoc.put("purchasePriceSnapshot", book.getPurchasePrice());
            loanDoc.put("dailyOverdueRateSnapshot", dailyRate);
            loanDoc.put("checkoutDate", checkoutDateIso);
            loanDoc.put("dueDate", dueDateIso);
            loanDoc.put("returnDate", null);
            loanDoc.put("status", Loan.STATUS_ACTIVE);
            String cleanNotes = InputValidators.safeTrim(notes);
            loanDoc.put("notes", cleanNotes.isEmpty() ? null : cleanNotes);
            loanDoc.put("estimatedOverdueChargeAtReturn", null);
            loanDoc.put("sampleData", false);
            loanDoc.put("checkoutByUid", actingUid);
            loanDoc.put("returnedByUid", null);
            loanDoc.put("createdAt", now);
            loanDoc.put("updatedAt", now);
            transaction.set(loanRef, loanDoc);

            return loanRef.getId();
        }).addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to record book checkout.")));
    }

    /**
     * Atomically marks an active loan as returned and restores one available copy to the book.
     */
    public void returnBook(
            String loanId,
            String returnDateIso,
            LocalDate today,
            String actingUid,
            ResultCallback<Void> callback) {
        DocumentReference loanRef = firestore.collection(FirestoreCollections.LOANS).document(loanId);

        firestore.runTransaction(transaction -> {
            DocumentSnapshot loanSnap = transaction.get(loanRef);
            if (!loanSnap.exists()) {
                throw new FirebaseFirestoreException("Loan record no longer exists.", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            Loan loan = loanSnap.toObject(Loan.class);
            if (loan == null) {
                throw new FirebaseFirestoreException("Unable to read loan data.", FirebaseFirestoreException.Code.DATA_LOSS);
            }
            loan.setId(loanSnap.getId());

            DocumentReference bookRef = firestore.collection(FirestoreCollections.BOOKS).document(loan.getBookId());
            DocumentSnapshot bookSnap = transaction.get(bookRef);
            if (!bookSnap.exists()) {
                throw new FirebaseFirestoreException("Associated book record no longer exists.", FirebaseFirestoreException.Code.NOT_FOUND);
            }
            Book book = bookSnap.toObject(Book.class);

            String transitionError = InventoryRules.validateReturnTransition(loan, book, returnDateIso, today);
            if (transitionError != null) {
                throw new FirebaseFirestoreException(transitionError, FirebaseFirestoreException.Code.FAILED_PRECONDITION);
            }

            // Compute estimated overdue charge as of the return date.
            Loan simulatedReturn = new Loan();
            simulatedReturn.setCheckoutDate(loan.getCheckoutDate());
            simulatedReturn.setDueDate(loan.getDueDate());
            simulatedReturn.setReturnDate(returnDateIso);
            simulatedReturn.setStatus(Loan.STATUS_RETURNED);
            simulatedReturn.setDailyOverdueRateSnapshot(loan.getDailyOverdueRateSnapshot());
            simulatedReturn.setPurchasePriceSnapshot(loan.getPurchasePriceSnapshot());
            LoanCalculator.LoanMetrics metrics = LoanCalculator.evaluate(simulatedReturn, today);

            Timestamp now = Timestamp.now();
            Map<String, Object> bookUpdate = new HashMap<>();
            bookUpdate.put("availableCopies", book.getAvailableCopies() + 1);
            bookUpdate.put("updatedAt", now);
            bookUpdate.put("updatedByUid", actingUid);
            transaction.update(bookRef, bookUpdate);

            Map<String, Object> loanUpdate = new HashMap<>();
            loanUpdate.put("status", Loan.STATUS_RETURNED);
            loanUpdate.put("returnDate", returnDateIso);
            loanUpdate.put("returnedByUid", actingUid);
            loanUpdate.put("estimatedOverdueChargeAtReturn", metrics.getEstimatedOverdueCharge().doubleValue());
            loanUpdate.put("updatedAt", now);
            transaction.update(loanRef, loanUpdate);

            return null;
        }).addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e -> callback.onError(ErrorMapper.map(e, "Failed to record book return.")));
    }

    private List<Loan> extractAndSortLoans(List<DocumentSnapshot> documents) {
        List<Loan> loans = new ArrayList<>();
        if (documents != null) {
            for (DocumentSnapshot doc : documents) {
                Loan loan = doc.toObject(Loan.class);
                if (loan != null) {
                    loan.setId(doc.getId());
                    loans.add(loan);
                }
            }
        }
        loans.sort(Comparator.comparing(
                (Loan l) -> l.getCheckoutDate() != null ? l.getCheckoutDate() : "",
                Comparator.reverseOrder()
        ));
        return loans;
    }
}
