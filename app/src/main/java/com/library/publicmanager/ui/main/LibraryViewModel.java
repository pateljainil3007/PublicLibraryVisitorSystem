package com.library.publicmanager.ui.main;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MediatorLiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.DashboardStats;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.domain.LoanCalculator;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/**
 * Shared reactive ViewModel for approved staff sessions in {@link MainActivity}.
 */
public class LibraryViewModel extends ViewModel {

    private final LibraryRepository libraryRepository = new LibraryRepository();
    private final AdminRepository adminRepository = new AdminRepository();

    private final MutableLiveData<StaffAccount> currentStaff = new MutableLiveData<>();
    private final MutableLiveData<LendingConfig> lendingConfig = new MutableLiveData<>(LendingConfig.defaults());

    private final MutableLiveData<List<Visitor>> visitors = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> visitorsLoading = new MutableLiveData<>(true);
    private final MutableLiveData<String> visitorsError = new MutableLiveData<>();

    private final MutableLiveData<List<Book>> books = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> booksLoading = new MutableLiveData<>(true);
    private final MutableLiveData<String> booksError = new MutableLiveData<>();

    private final MutableLiveData<List<Loan>> loans = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> loansLoading = new MutableLiveData<>(true);
    private final MutableLiveData<String> loansError = new MutableLiveData<>();

    private final MutableLiveData<Integer> pendingStaffCount = new MutableLiveData<>(0);

    private final MediatorLiveData<DashboardStats> dashboardStats = new MediatorLiveData<>();

    private ListenerRegistration visitorsReg;
    private ListenerRegistration booksReg;
    private ListenerRegistration loansReg;
    private ListenerRegistration adminStaffReg;
    private boolean libraryListenersStarted = false;

    public LibraryViewModel() {
        dashboardStats.addSource(visitors, v -> recomputeDashboardStats());
        dashboardStats.addSource(books, b -> recomputeDashboardStats());
        dashboardStats.addSource(loans, l -> recomputeDashboardStats());
    }

    public void setCurrentStaff(StaffAccount staff) {
        currentStaff.setValue(staff);
        if (staff != null && staff.isApproved()) {
            ensureLibraryListenersStarted();
            refreshLendingConfig();
            if (staff.isAdmin()) {
                ensureAdminStaffListenerStarted();
            } else {
                stopAdminStaffListener();
                pendingStaffCount.setValue(0);
            }
        } else {
            stopAllDataListeners();
        }
    }

    public void retryAllListeners() {
        stopAllDataListeners();
        StaffAccount staff = currentStaff.getValue();
        if (staff != null && staff.isApproved()) {
            ensureLibraryListenersStarted();
            refreshLendingConfig();
            if (staff.isAdmin()) {
                ensureAdminStaffListenerStarted();
            }
        }
    }

    public void refreshLendingConfig() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig result) {
                lendingConfig.setValue(result);
            }

            @Override
            public void onError(String message) {
                // Keep previous/default config if transient error occurs.
            }
        });
    }

    private void ensureLibraryListenersStarted() {
        if (libraryListenersStarted) {
            return;
        }
        libraryListenersStarted = true;
        visitorsLoading.setValue(true);
        visitorsError.setValue(null);
        booksLoading.setValue(true);
        booksError.setValue(null);
        loansLoading.setValue(true);
        loansError.setValue(null);

        visitorsReg = libraryRepository.observeVisitors(new LibraryRepository.ListListener<Visitor>() {
            @Override
            public void onDataChanged(List<Visitor> items) {
                visitorsLoading.setValue(false);
                visitorsError.setValue(null);
                visitors.setValue(items);
            }

            @Override
            public void onError(String message) {
                visitorsLoading.setValue(false);
                visitorsError.setValue(message);
            }
        });

        booksReg = libraryRepository.observeBooks(new LibraryRepository.ListListener<Book>() {
            @Override
            public void onDataChanged(List<Book> items) {
                booksLoading.setValue(false);
                booksError.setValue(null);
                books.setValue(items);
            }

            @Override
            public void onError(String message) {
                booksLoading.setValue(false);
                booksError.setValue(message);
            }
        });

        loansReg = libraryRepository.observeLoans(new LibraryRepository.ListListener<Loan>() {
            @Override
            public void onDataChanged(List<Loan> items) {
                loansLoading.setValue(false);
                loansError.setValue(null);
                loans.setValue(items);
            }

            @Override
            public void onError(String message) {
                loansLoading.setValue(false);
                loansError.setValue(message);
            }
        });
    }

    private void ensureAdminStaffListenerStarted() {
        if (adminStaffReg != null) {
            return;
        }
        adminStaffReg = adminRepository.observeAllUsers(new AdminRepository.StaffListListener() {
            @Override
            public void onStaffListChanged(List<StaffAccount> accounts) {
                int pending = 0;
                for (StaffAccount account : accounts) {
                    if (account.getUserRole() == UserRole.PENDING) {
                        pending++;
                    }
                }
                pendingStaffCount.setValue(pending);
            }

            @Override
            public void onError(String message) {
                // Non-fatal badge update failure.
            }
        });
    }

    private void stopAdminStaffListener() {
        if (adminStaffReg != null) {
            adminStaffReg.remove();
            adminStaffReg = null;
        }
    }

    public void stopAllDataListeners() {
        libraryListenersStarted = false;
        if (visitorsReg != null) {
            visitorsReg.remove();
            visitorsReg = null;
        }
        if (booksReg != null) {
            booksReg.remove();
            booksReg = null;
        }
        if (loansReg != null) {
            loansReg.remove();
            loansReg = null;
        }
        stopAdminStaffListener();
    }

    private void recomputeDashboardStats() {
        List<Visitor> visitorList = visitors.getValue();
        List<Book> bookList = books.getValue();
        List<Loan> loanList = loans.getValue();

        int activeVisitors = 0;
        int archivedVisitors = 0;
        boolean hasSample = false;
        if (visitorList != null) {
            for (Visitor v : visitorList) {
                if (v.isSampleData()) {
                    hasSample = true;
                }
                if (v.isArchived()) {
                    archivedVisitors++;
                } else {
                    activeVisitors++;
                }
            }
        }

        int activeBookTitles = 0;
        int totalCopies = 0;
        int availableCopies = 0;
        if (bookList != null) {
            for (Book b : bookList) {
                if (b.isSampleData()) {
                    hasSample = true;
                }
                if (!b.isArchived()) {
                    activeBookTitles++;
                    totalCopies += b.getTotalCopies();
                    availableCopies += b.getAvailableCopies();
                }
            }
        }

        int activeLoans = 0;
        int overdueLoans = 0;
        LocalDate today = LocalDate.now();
        if (loanList != null) {
            for (Loan l : loanList) {
                if (l.isSampleData()) {
                    hasSample = true;
                }
                if (l.isActive()) {
                    activeLoans++;
                    try {
                        if (LoanCalculator.evaluate(l, today).isOverdueNow()) {
                            overdueLoans++;
                        }
                    } catch (IllegalArgumentException ignored) {
                        // Skip malformed dates defensively.
                    }
                }
            }
        }

        dashboardStats.setValue(new DashboardStats(
                activeVisitors,
                archivedVisitors,
                activeBookTitles,
                totalCopies,
                availableCopies,
                activeLoans,
                overdueLoans,
                hasSample));
    }

    public LiveData<StaffAccount> getCurrentStaff() {
        return currentStaff;
    }

    public LiveData<LendingConfig> getLendingConfig() {
        return lendingConfig;
    }

    public LiveData<List<Visitor>> getVisitors() {
        return visitors;
    }

    public LiveData<Boolean> getVisitorsLoading() {
        return visitorsLoading;
    }

    public LiveData<String> getVisitorsError() {
        return visitorsError;
    }

    public LiveData<List<Book>> getBooks() {
        return books;
    }

    public LiveData<Boolean> getBooksLoading() {
        return booksLoading;
    }

    public LiveData<String> getBooksError() {
        return booksError;
    }

    public LiveData<List<Loan>> getLoans() {
        return loans;
    }

    public LiveData<Boolean> getLoansLoading() {
        return loansLoading;
    }

    public LiveData<String> getLoansError() {
        return loansError;
    }

    public LiveData<Integer> getPendingStaffCount() {
        return pendingStaffCount;
    }

    public LiveData<DashboardStats> getDashboardStats() {
        return dashboardStats;
    }

    @Override
    protected void onCleared() {
        stopAllDataListeners();
        super.onCleared();
    }
}
