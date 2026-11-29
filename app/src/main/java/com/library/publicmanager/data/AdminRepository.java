package com.library.publicmanager.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.domain.AuthorizationEvaluator;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.SampleDataFactory;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Administrator-only operations: staff approval/role updates, lending configuration,
 * and idempotent demonstration sample data loading/removal.
 * Backend authorization is enforced via Firestore Security Rules.
 */
public class AdminRepository {

    public interface StaffListListener {
        void onStaffListChanged(List<StaffAccount> accounts);

        void onError(String message);
    }

    public static final class SampleDataSummary {
        private final int addedVisitors;
        private final int addedBooks;
        private final int addedLoans;
        private final int skippedExisting;
        private final int removedVisitors;
        private final int removedBooks;
        private final int removedLoans;
        private final int preservedReferencedRecords;

        public SampleDataSummary(
                int addedVisitors,
                int addedBooks,
                int addedLoans,
                int skippedExisting,
                int removedVisitors,
                int removedBooks,
                int removedLoans,
                int preservedReferencedRecords) {
            this.addedVisitors = addedVisitors;
            this.addedBooks = addedBooks;
            this.addedLoans = addedLoans;
            this.skippedExisting = skippedExisting;
            this.removedVisitors = removedVisitors;
            this.removedBooks = removedBooks;
            this.removedLoans = removedLoans;
            this.preservedReferencedRecords = preservedReferencedRecords;
        }

        public int getAddedVisitors() {
            return addedVisitors;
        }

        public int getAddedBooks() {
            return addedBooks;
        }

        public int getAddedLoans() {
            return addedLoans;
        }

        public int getSkippedExisting() {
            return skippedExisting;
        }

        public int getRemovedVisitors() {
            return removedVisitors;
        }

        public int getRemovedBooks() {
            return removedBooks;
        }

        public int getRemovedLoans() {
            return removedLoans;
        }

        public int getPreservedReferencedRecords() {
            return preservedReferencedRecords;
        }
    }

    private final FirebaseFirestore firestore;

    public AdminRepository() {
        this(FirebaseFirestore.getInstance());
    }

    public AdminRepository(FirebaseFirestore firestore) {
        this.firestore = firestore;
    }

    public ListenerRegistration observeAllStaffAccounts(StaffListListener listener) {
        return firestore.collection(FirestoreCollections.STAFF_ACCOUNTS)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null) {
                        listener.onError(ErrorMapper.map(error, "Failed to load staff accounts."));
                        return;
                    }
                    List<StaffAccount> list = new ArrayList<>();
                    if (snapshot != null) {
                        for (DocumentSnapshot doc : snapshot.getDocuments()) {
                            StaffAccount account = doc.toObject(StaffAccount.class);
                            if (account != null) {
                                if (account.getUid() == null) {
                                    account.setUid(doc.getId());
                                }
                                list.add(account);
                            }
                        }
                    }
                    listener.onStaffListChanged(list);
                });
    }

    public void updateStaffAccess(
            StaffAccount actingAdmin,
            StaffAccount targetAccount,
            String newStatus,
            String newRole,
            String reviewNote,
            ResultCallback<Void> callback) {
        if (actingAdmin == null || !actingAdmin.isAdmin()) {
            callback.onError("Only approved administrators can change staff permissions.");
            return;
        }
        AuthorizationEvaluator.ValidationResult check = AuthorizationEvaluator.validateAdminAccountChange(
                actingAdmin.getUid(),
                targetAccount,
                newStatus,
                newRole);
        if (!check.isValid()) {
            callback.onError(check.getErrorMessage());
            return;
        }

        Timestamp now = Timestamp.now();
        Map<String, Object> updates = new HashMap<>();
        updates.put("status", newStatus);
        updates.put("role", newRole);
        updates.put("reviewedByUid", actingAdmin.getUid());
        updates.put("reviewedByEmail", actingAdmin.getEmail());
        updates.put("reviewNote", InputValidators.safeTrim(reviewNote).isEmpty() ? null : InputValidators.safeTrim(reviewNote));
        updates.put("reviewedAt", now);
        updates.put("updatedAt", now);

        firestore.collection(FirestoreCollections.STAFF_ACCOUNTS)
                .document(targetAccount.getUid())
                .update(updates)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to update staff account status.")));
    }

    public void fetchLendingConfig(ResultCallback<LendingConfig> callback) {
        firestore.collection(FirestoreCollections.LIBRARY_SETTINGS)
                .document(FirestoreCollections.DOC_LENDING_CONFIG)
                .get()
                .addOnSuccessListener(snapshot -> {
                    if (!snapshot.exists()) {
                        callback.onSuccess(LendingConfig.defaults());
                        return;
                    }
                    LendingConfig config = snapshot.toObject(LendingConfig.class);
                    callback.onSuccess(config != null ? config : LendingConfig.defaults());
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Unable to load lending policy configuration.")));
    }

    public void saveLendingConfig(
            LendingConfig config,
            String actingAdminUid,
            ResultCallback<Void> callback) {
        Timestamp now = Timestamp.now();
        Map<String, Object> payload = new HashMap<>();
        payload.put("defaultLoanDays", config.getDefaultLoanDays());
        payload.put("dailyOverdueRate", config.getDailyOverdueRate());
        payload.put("currencyCode", InputValidators.safeTrim(config.getCurrencyCode()).isEmpty()
                ? LendingConfig.DEFAULT_CURRENCY_CODE
                : InputValidators.safeTrim(config.getCurrencyCode()));
        payload.put("updatedAt", now);
        payload.put("updatedByUid", actingAdminUid);

        firestore.collection(FirestoreCollections.LIBRARY_SETTINGS)
                .document(FirestoreCollections.DOC_LENDING_CONFIG)
                .set(payload)
                .addOnSuccessListener(unused -> callback.onSuccess(null))
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to save lending policy settings.")));
    }

    /**
     * Safely and idempotently seeds sample visitors, books, and loans without overwriting
     * or duplicating existing records.
     */
    public void seedSampleData(String actingAdminUid, ResultCallback<SampleDataSummary> callback) {
        fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig config) {
                executeIdempotentSeed(actingAdminUid, config, callback);
            }

            @Override
            public void onError(String message) {
                // Fall back to default config if settings doc isn't readable yet, or propagate?
                // Propagate real permission/network failures so errors are never hidden.
                callback.onError(message);
            }
        });
    }

    private void executeIdempotentSeed(
            String actingAdminUid,
            LendingConfig config,
            ResultCallback<SampleDataSummary> callback) {
        Timestamp now = Timestamp.now();
        LocalDate today = LocalDate.now();
        List<Visitor> sampleVisitors = SampleDataFactory.createSampleVisitors(actingAdminUid, now);
        List<Book> sampleBooks = SampleDataFactory.createSampleBooks(actingAdminUid, now);
        List<Loan> sampleLoans = SampleDataFactory.createSampleLoans(actingAdminUid, today, config, now);

        List<Task<DocumentSnapshot>> checks = new ArrayList<>();
        for (Visitor v : sampleVisitors) {
            checks.add(firestore.collection(FirestoreCollections.VISITORS).document(v.getId()).get());
        }
        for (Book b : sampleBooks) {
            checks.add(firestore.collection(FirestoreCollections.BOOKS).document(b.getId()).get());
        }
        for (Loan l : sampleLoans) {
            checks.add(firestore.collection(FirestoreCollections.LOANS).document(l.getId()).get());
        }

        Tasks.whenAllSuccess(checks)
                .addOnSuccessListener(results -> {
                    WriteBatch batch = firestore.batch();
                    int index = 0;
                    int addedVisitors = 0;
                    int addedBooks = 0;
                    int addedLoans = 0;
                    int skipped = 0;

                    for (Visitor v : sampleVisitors) {
                        DocumentSnapshot snap = (DocumentSnapshot) results.get(index++);
                        if (!snap.exists()) {
                            DocumentReference ref = firestore.collection(FirestoreCollections.VISITORS).document(v.getId());
                            batch.set(ref, v);
                            addedVisitors++;
                        } else {
                            skipped++;
                        }
                    }

                    for (Book b : sampleBooks) {
                        DocumentSnapshot snap = (DocumentSnapshot) results.get(index++);
                        if (!snap.exists()) {
                            DocumentReference ref = firestore.collection(FirestoreCollections.BOOKS).document(b.getId());
                            batch.set(ref, b);
                            addedBooks++;
                        } else {
                            skipped++;
                        }
                    }

                    for (Loan l : sampleLoans) {
                        DocumentSnapshot snap = (DocumentSnapshot) results.get(index++);
                        if (!snap.exists()) {
                            DocumentReference ref = firestore.collection(FirestoreCollections.LOANS).document(l.getId());
                            batch.set(ref, l);
                            addedLoans++;
                        } else {
                            skipped++;
                        }
                    }

                    if (addedVisitors == 0 && addedBooks == 0 && addedLoans == 0) {
                        callback.onSuccess(new SampleDataSummary(0, 0, 0, skipped, 0, 0, 0, 0));
                        return;
                    }

                    final int finalVisitors = addedVisitors;
                    final int finalBooks = addedBooks;
                    final int finalLoans = addedLoans;
                    final int finalSkipped = skipped;
                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onSuccess(new SampleDataSummary(
                                    finalVisitors, finalBooks, finalLoans, finalSkipped,
                                    0, 0, 0, 0)))
                            .addOnFailureListener(e ->
                                    callback.onError(ErrorMapper.map(e, "Failed to insert sample records.")));
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to check existing records before seeding.")));
    }

    /**
     * Removes sample records flagged {@code sampleData == true}.
     * Any sample visitor or book referenced by a non-sample loan is preserved to protect real lending history.
     */
    public void removeSampleData(ResultCallback<SampleDataSummary> callback) {
        Task<QuerySnapshot> sampleLoansTask = firestore.collection(FirestoreCollections.LOANS)
                .whereEqualTo("sampleData", true)
                .get();
        Task<QuerySnapshot> nonSampleLoansTask = firestore.collection(FirestoreCollections.LOANS)
                .whereEqualTo("sampleData", false)
                .get();
        Task<QuerySnapshot> sampleBooksTask = firestore.collection(FirestoreCollections.BOOKS)
                .whereEqualTo("sampleData", true)
                .get();
        Task<QuerySnapshot> sampleVisitorsTask = firestore.collection(FirestoreCollections.VISITORS)
                .whereEqualTo("sampleData", true)
                .get();

        Tasks.whenAllSuccess(sampleLoansTask, nonSampleLoansTask, sampleBooksTask, sampleVisitorsTask)
                .addOnSuccessListener(results -> {
                    QuerySnapshot sampleLoans = (QuerySnapshot) results.get(0);
                    QuerySnapshot realLoans = (QuerySnapshot) results.get(1);
                    QuerySnapshot sampleBooks = (QuerySnapshot) results.get(2);
                    QuerySnapshot sampleVisitors = (QuerySnapshot) results.get(3);

                    Set<String> protectedVisitorIds = new HashSet<>();
                    Set<String> protectedBookIds = new HashSet<>();
                    for (DocumentSnapshot doc : realLoans.getDocuments()) {
                        Loan loan = doc.toObject(Loan.class);
                        if (loan != null) {
                            if (loan.getVisitorId() != null) {
                                protectedVisitorIds.add(loan.getVisitorId());
                            }
                            if (loan.getBookId() != null) {
                                protectedBookIds.add(loan.getBookId());
                            }
                        }
                    }

                    WriteBatch batch = firestore.batch();
                    int removedLoans = 0;
                    int removedBooks = 0;
                    int removedVisitors = 0;
                    int preserved = 0;

                    for (DocumentSnapshot doc : sampleLoans.getDocuments()) {
                        batch.delete(doc.getReference());
                        removedLoans++;
                    }
                    for (DocumentSnapshot doc : sampleBooks.getDocuments()) {
                        if (protectedBookIds.contains(doc.getId())) {
                            preserved++;
                        } else {
                            batch.delete(doc.getReference());
                            removedBooks++;
                        }
                    }
                    for (DocumentSnapshot doc : sampleVisitors.getDocuments()) {
                        if (protectedVisitorIds.contains(doc.getId())) {
                            preserved++;
                        } else {
                            batch.delete(doc.getReference());
                            removedVisitors++;
                        }
                    }

                    if (removedLoans == 0 && removedBooks == 0 && removedVisitors == 0) {
                        callback.onSuccess(new SampleDataSummary(0, 0, 0, 0, 0, 0, 0, preserved));
                        return;
                    }

                    final int fLoans = removedLoans;
                    final int fBooks = removedBooks;
                    final int fVisitors = removedVisitors;
                    final int fPreserved = preserved;
                    batch.commit()
                            .addOnSuccessListener(unused -> callback.onSuccess(new SampleDataSummary(
                                    0, 0, 0, 0,
                                    fVisitors, fBooks, fLoans, fPreserved)))
                            .addOnFailureListener(e ->
                                    callback.onError(ErrorMapper.map(e, "Failed to remove sample data.")));
                })
                .addOnFailureListener(e ->
                        callback.onError(ErrorMapper.map(e, "Failed to query sample records for removal.")));
    }
}
