package com.library.publicmanager.data.model;

/**
 * Summary counts displayed on the Dashboard screen.
 */
public class DashboardStats {

    private final int activeVisitorsCount;
    private final int archivedVisitorsCount;
    private final int activeBookTitlesCount;
    private final int totalBookCopiesCount;
    private final int availableBookCopiesCount;
    private final int activeLoansCount;
    private final int overdueLoansCount;
    private final boolean sampleDataPresent;

    public DashboardStats(
            int activeVisitorsCount,
            int archivedVisitorsCount,
            int activeBookTitlesCount,
            int totalBookCopiesCount,
            int availableBookCopiesCount,
            int activeLoansCount,
            int overdueLoansCount,
            boolean sampleDataPresent) {
        this.activeVisitorsCount = activeVisitorsCount;
        this.archivedVisitorsCount = archivedVisitorsCount;
        this.activeBookTitlesCount = activeBookTitlesCount;
        this.totalBookCopiesCount = totalBookCopiesCount;
        this.availableBookCopiesCount = availableBookCopiesCount;
        this.activeLoansCount = activeLoansCount;
        this.overdueLoansCount = overdueLoansCount;
        this.sampleDataPresent = sampleDataPresent;
    }

    public int getActiveVisitorsCount() {
        return activeVisitorsCount;
    }

    public int getArchivedVisitorsCount() {
        return archivedVisitorsCount;
    }

    public int getActiveBookTitlesCount() {
        return activeBookTitlesCount;
    }

    public int getTotalBookCopiesCount() {
        return totalBookCopiesCount;
    }

    public int getAvailableBookCopiesCount() {
        return availableBookCopiesCount;
    }

    public int getActiveLoansCount() {
        return activeLoansCount;
    }

    public int getOverdueLoansCount() {
        return overdueLoansCount;
    }

    public boolean isSampleDataPresent() {
        return sampleDataPresent;
    }
}
