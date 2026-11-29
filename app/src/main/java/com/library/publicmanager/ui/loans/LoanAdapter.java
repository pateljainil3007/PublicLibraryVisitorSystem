package com.library.publicmanager.ui.loans;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.databinding.ItemLoanBinding;
import com.library.publicmanager.domain.LoanCalculator;
import com.library.publicmanager.ui.common.UiFormatters;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Reusable RecyclerView adapter for displaying loans across Loans, Dashboard,
 * Visitor Detail, Book Detail, and Reports screens.
 */
public class LoanAdapter extends RecyclerView.Adapter<LoanAdapter.LoanViewHolder> {

    public interface LoanActionListener {
        void onLoanSelected(Loan loan);

        void onReturnClicked(Loan loan);
    }

    private final List<Loan> items = new ArrayList<>();
    private final LoanActionListener listener;
    private final boolean showReturnAction;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    public LoanAdapter(boolean showReturnAction, LoanActionListener listener) {
        this.showReturnAction = showReturnAction;
        this.listener = listener;
    }

    public void setLendingConfig(LendingConfig config) {
        if (config != null) {
            this.lendingConfig = config;
            notifyDataSetChanged();
        }
    }

    public void submitList(List<Loan> loans) {
        items.clear();
        if (loans != null) {
            items.addAll(loans);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public LoanViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemLoanBinding binding = ItemLoanBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false);
        return new LoanViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull LoanViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class LoanViewHolder extends RecyclerView.ViewHolder {
        private final ItemLoanBinding binding;

        LoanViewHolder(ItemLoanBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Loan loan) {
            binding.tvBookTitle.setText(loan.getBookTitleSnapshot() != null
                    ? loan.getBookTitleSnapshot()
                    : "Book #" + loan.getBookId());

            if (loan.isSampleData()) {
                UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                        R.color.sample_badge_bg, R.color.sample_badge_fg);
                binding.tvSampleBadge.setVisibility(View.VISIBLE);
            } else {
                binding.tvSampleBadge.setVisibility(View.GONE);
            }

            binding.tvLoanVisitor.setText(String.format(Locale.US,
                    "Visitor: %s • Catalog: %s",
                    loan.getVisitorNameSnapshot() != null ? loan.getVisitorNameSnapshot() : loan.getVisitorId(),
                    loan.getBookCatalogSnapshot() != null ? loan.getBookCatalogSnapshot() : "—"));

            StringBuilder dates = new StringBuilder();
            dates.append("Checked out: ").append(loan.getCheckoutDate())
                    .append(" • Due: ").append(loan.getDueDate());
            if (loan.isReturned() && loan.getReturnDate() != null) {
                dates.append(" • Returned: ").append(loan.getReturnDate());
            }
            binding.tvLoanDates.setText(dates.toString());

            String symbol = UiFormatters.currencySymbol(lendingConfig);
            try {
                LoanCalculator.LoanMetrics metrics = LoanCalculator.evaluate(loan, LocalDate.now());
                binding.tvLoanTimeline.setText(metrics.formatTimelineSummary());

                if (metrics.isReturned()) {
                    UiFormatters.styleBadge(binding.tvLoanStatusBadge, "RETURNED",
                            R.color.status_success_bg, R.color.status_success_fg);
                } else if (metrics.isOverdueNow()) {
                    UiFormatters.styleBadge(binding.tvLoanStatusBadge, "OVERDUE",
                            R.color.status_error_bg, R.color.status_error_fg);
                } else {
                    UiFormatters.styleBadge(binding.tvLoanStatusBadge, "ACTIVE",
                            R.color.status_info_bg, R.color.status_info_fg);
                }

                String chargeSummary = String.format(Locale.US,
                        "Purchase price: %s (separate) • Est. overdue charge: %s (%d d × %s/day)",
                        UiFormatters.formatMoney(metrics.getPurchasePrice().doubleValue(), symbol),
                        UiFormatters.formatMoney(metrics.getEstimatedOverdueCharge().doubleValue(), symbol),
                        metrics.getDaysOverdue(),
                        UiFormatters.formatMoney(metrics.getDailyRate().doubleValue(), symbol));
                binding.tvLoanCharges.setText(chargeSummary);
            } catch (IllegalArgumentException ex) {
                UiFormatters.styleBadge(binding.tvLoanStatusBadge,
                        loan.isReturned() ? "RETURNED" : "ACTIVE",
                        R.color.status_neutral_bg, R.color.status_neutral_fg);
                binding.tvLoanTimeline.setText("Invalid loan dates");
                binding.tvLoanCharges.setText("");
            }

            boolean canReturn = showReturnAction && loan.isActive();
            binding.layoutLoanActions.setVisibility(canReturn ? View.VISIBLE : View.GONE);
            binding.btnReturnBook.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onReturnClicked(loan);
                }
            });

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onLoanSelected(loan);
                }
            });
        }
    }
}
