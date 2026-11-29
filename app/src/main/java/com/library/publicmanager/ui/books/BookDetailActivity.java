package com.library.publicmanager.ui.books;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.R;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Loan;
import com.library.publicmanager.databinding.ActivityBookDetailBinding;
import com.library.publicmanager.ui.common.BaseApprovedActivity;
import com.library.publicmanager.ui.common.UiFormatters;
import com.library.publicmanager.ui.loans.CheckoutActivity;
import com.library.publicmanager.ui.loans.LoanAdapter;
import com.library.publicmanager.ui.loans.LoanDetailActivity;
import com.library.publicmanager.ui.loans.ReturnDialogHelper;

import java.util.List;
import java.util.Locale;

/**
 * Displays book catalog metadata, copy availability, replacement purchase price,
 * archive controls, and complete lending history for the book.
 */
public class BookDetailActivity extends BaseApprovedActivity implements LoanAdapter.LoanActionListener {

    public static final String EXTRA_BOOK_ID = "extra_book_id";

    private ActivityBookDetailBinding binding;
    private LibraryRepository repository;
    private AdminRepository adminRepository;
    private String bookId;
    private Book currentBook;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    private LoanAdapter loanAdapter;
    private ListenerRegistration loansReg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        bookId = getIntent().getStringExtra(EXTRA_BOOK_ID);
        if (bookId == null || bookId.trim().isEmpty()) {
            finish();
            return;
        }

        repository = new LibraryRepository();
        adminRepository = new AdminRepository();

        loanAdapter = new LoanAdapter(true, this);
        binding.rvBookLoans.setLayoutManager(new LinearLayoutManager(this));
        binding.rvBookLoans.setAdapter(loanAdapter);

        binding.btnEditBook.setOnClickListener(v -> {
            Intent intent = new Intent(this, BookFormActivity.class);
            intent.putExtra(BookFormActivity.EXTRA_BOOK_ID, bookId);
            startActivity(intent);
        });

        binding.btnArchiveBook.setOnClickListener(v -> confirmArchiveToggle());

        binding.btnCheckoutBook.setOnClickListener(v -> {
            Intent intent = new Intent(this, CheckoutActivity.class);
            intent.putExtra(CheckoutActivity.EXTRA_BOOK_ID, bookId);
            startActivity(intent);
        });

        loadLendingConfig();
        observeLoans();
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (bookId != null) {
            loadBook();
        }
    }

    private void loadLendingConfig() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig result) {
                lendingConfig = result;
                loanAdapter.setLendingConfig(result);
                if (currentBook != null) {
                    renderBook(currentBook);
                }
            }

            @Override
            public void onError(String message) {
                // Keep defaults.
            }
        });
    }

    private void loadBook() {
        binding.progressBookDetail.setVisibility(View.VISIBLE);
        repository.getBookById(bookId, new ResultCallback<Book>() {
            @Override
            public void onSuccess(Book book) {
                binding.progressBookDetail.setVisibility(View.GONE);
                binding.tvBookDetailError.setVisibility(View.GONE);
                currentBook = book;
                renderBook(book);
            }

            @Override
            public void onError(String message) {
                binding.progressBookDetail.setVisibility(View.GONE);
                showError(message);
            }
        });
    }

    private void renderBook(Book book) {
        binding.tvBookTitle.setText(book.getTitle());
        binding.tvBookAuthor.setText("By " + book.getAuthor());

        StringBuilder info = new StringBuilder();
        info.append("ISBN / Catalog #: ").append(book.getIsbnOrCatalog())
                .append("\nCategory: ").append(book.getCategory());
        if (book.getPublicationYear() != null) {
            info.append("\nPublication Year: ").append(book.getPublicationYear());
        }
        binding.tvBookCatalogInfo.setText(info.toString());

        binding.tvBookInventory.setText(String.format(Locale.US,
                "Inventory: %d available of %d total (%d currently borrowed)",
                book.getAvailableCopies(),
                book.getTotalCopies(),
                book.getBorrowedCopies()));

        String symbol = UiFormatters.currencySymbol(lendingConfig);
        binding.tvBookPurchasePrice.setText(String.format(Locale.US,
                "Catalog Purchase Price: %s — %s",
                UiFormatters.formatMoney(book.getPurchasePrice(), symbol),
                getString(R.string.purchase_price_disclaimer)));

        if (book.isSampleData()) {
            UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                    R.color.sample_badge_bg, R.color.sample_badge_fg);
            binding.tvSampleBadge.setVisibility(View.VISIBLE);
        } else {
            binding.tvSampleBadge.setVisibility(View.GONE);
        }

        if (book.isArchived()) {
            UiFormatters.styleBadge(binding.tvBookStatusBadge, "ARCHIVED",
                    R.color.status_neutral_bg, R.color.status_neutral_fg);
            binding.btnArchiveBook.setText("Restore");
            binding.btnCheckoutBook.setEnabled(false);
        } else if (book.getAvailableCopies() > 0) {
            UiFormatters.styleBadge(binding.tvBookStatusBadge, "AVAILABLE",
                    R.color.status_success_bg, R.color.status_success_fg);
            binding.btnArchiveBook.setText("Archive");
            binding.btnCheckoutBook.setEnabled(true);
        } else {
            UiFormatters.styleBadge(binding.tvBookStatusBadge, "ALL OUT",
                    R.color.status_warning_bg, R.color.status_warning_fg);
            binding.btnArchiveBook.setText("Archive");
            binding.btnCheckoutBook.setEnabled(false);
        }
    }

    private void observeLoans() {
        loansReg = repository.observeLoansForBook(bookId, new LibraryRepository.ListListener<Loan>() {
            @Override
            public void onDataChanged(List<Loan> items) {
                loanAdapter.submitList(items);
                binding.tvNoBookLoans.setVisibility(items.isEmpty() ? View.VISIBLE : View.GONE);
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    private void confirmArchiveToggle() {
        if (currentBook == null) {
            return;
        }
        boolean targetArchive = !currentBook.isArchived();
        String title = targetArchive ? "Archive Book?" : "Restore Book?";
        String msg = targetArchive
                ? "Archived books cannot be checked out while keeping past lending history intact."
                : "Restore this book to active library circulation.";

        new AlertDialog.Builder(this)
                .setTitle(title)
                .setMessage(msg)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Confirm", (dialog, which) -> {
                    binding.progressBookDetail.setVisibility(View.VISIBLE);
                    repository.setBookArchived(currentBook, targetArchive, getActingUid(), new ResultCallback<Void>() {
                        @Override
                        public void onSuccess(Void result) {
                            binding.progressBookDetail.setVisibility(View.GONE);
                            Toast.makeText(BookDetailActivity.this,
                                    targetArchive ? "Book archived." : "Book restored.",
                                    Toast.LENGTH_SHORT).show();
                            loadBook();
                        }

                        @Override
                        public void onError(String message) {
                            binding.progressBookDetail.setVisibility(View.GONE);
                            showError(message);
                        }
                    });
                })
                .show();
    }

    private void showError(String message) {
        binding.tvBookDetailError.setText(message);
        binding.tvBookDetailError.setVisibility(View.VISIBLE);
    }

    @Override
    public void onLoanSelected(Loan loan) {
        Intent intent = new Intent(this, LoanDetailActivity.class);
        intent.putExtra(LoanDetailActivity.EXTRA_LOAN_ID, loan.getId());
        startActivity(intent);
    }

    @Override
    public void onReturnClicked(Loan loan) {
        ReturnDialogHelper.showReturnConfirmation(this, loan, lendingConfig, getActingUid(), this::loadBook);
    }

    @Override
    protected void onDestroy() {
        if (loansReg != null) {
            loansReg.remove();
        }
        super.onDestroy();
    }
}
