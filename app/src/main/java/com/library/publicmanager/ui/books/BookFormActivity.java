package com.library.publicmanager.ui.books;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.databinding.ActivityBookFormBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.InventoryRules;
import com.library.publicmanager.ui.common.BaseApprovedActivity;

import java.util.Locale;

/**
 * Form screen for adding a new book or editing an existing catalog item.
 * Prevents invalid copy counts and maintains accurate availability on edits.
 */
public class BookFormActivity extends BaseApprovedActivity {

    public static final String EXTRA_BOOK_ID = "extra_book_id";

    private static final String[] STANDARD_CATEGORIES = {
            "Fiction", "Non-Fiction", "Science", "History",
            "Biography", "Children", "Technology", "Reference", "Arts"
    };

    private ActivityBookFormBinding binding;
    private LibraryRepository repository;
    private Book editingBook;
    private boolean availableManuallyEdited = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityBookFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        repository = new LibraryRepository();

        ArrayAdapter<String> categoryAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_dropdown_item_1line,
                STANDARD_CATEGORIES);
        binding.actCategory.setAdapter(categoryAdapter);

        setupInventoryAutoUpdate();
        binding.btnSaveBook.setOnClickListener(v -> attemptSave());

        String bookId = getIntent().getStringExtra(EXTRA_BOOK_ID);
        if (bookId != null && !bookId.trim().isEmpty()) {
            binding.toolbar.setTitle("Edit Book");
            loadBook(bookId);
        } else {
            binding.toolbar.setTitle("Add Book");
            binding.etTotalCopies.setText("1");
            binding.etAvailableCopies.setText("1");
        }
    }

    private void setupInventoryAutoUpdate() {
        binding.etTotalCopies.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String totalStr = s != null ? s.toString().trim() : "";
                if (editingBook != null) {
                    int borrowed = editingBook.getBorrowedCopies();
                    try {
                        int newTotal = Integer.parseInt(totalStr);
                        int computedAvail = Math.max(0, newTotal - borrowed);
                        binding.etAvailableCopies.setText(String.valueOf(computedAvail));
                    } catch (NumberFormatException ignored) {
                        // Validation on save will report cleanly.
                    }
                } else if (!availableManuallyEdited) {
                    binding.etAvailableCopies.setText(totalStr);
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.etAvailableCopies.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                if (binding.etAvailableCopies.hasFocus()) {
                    availableManuallyEdited = true;
                }
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private void loadBook(String bookId) {
        setLoading(true);
        repository.getBookById(bookId, new ResultCallback<Book>() {
            @Override
            public void onSuccess(Book book) {
                setLoading(false);
                editingBook = book;
                binding.etTitle.setText(book.getTitle());
                binding.etAuthor.setText(book.getAuthor());
                binding.etIsbn.setText(book.getIsbnOrCatalog());
                binding.actCategory.setText(book.getCategory(), false);
                if (book.getPublicationYear() != null) {
                    binding.etPublicationYear.setText(String.valueOf(book.getPublicationYear()));
                }
                binding.etTotalCopies.setText(String.valueOf(book.getTotalCopies()));
                binding.etAvailableCopies.setText(String.valueOf(book.getAvailableCopies()));
                binding.etPurchasePrice.setText(String.format(Locale.US, "%.2f", book.getPurchasePrice()));

                // In edit mode, available copies is automatically derived from total - borrowed
                // inside a transaction so active loans remain accurate.
                binding.etAvailableCopies.setEnabled(false);
                binding.tvInventoryHelper.setText(String.format(Locale.US,
                        "Currently borrowed copies: %d. Available copies automatically adjusts as (Total - %d).",
                        book.getBorrowedCopies(),
                        book.getBorrowedCopies()));
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
                binding.btnSaveBook.setEnabled(false);
            }
        });
    }

    private void attemptSave() {
        clearErrors();

        String title = textOf(binding.etTitle);
        String author = textOf(binding.etAuthor);
        String isbn = textOf(binding.etIsbn);
        String category = binding.actCategory.getText() != null
                ? binding.actCategory.getText().toString().trim()
                : "";
        String yearStr = textOf(binding.etPublicationYear);
        String totalStr = textOf(binding.etTotalCopies);
        String availStr = textOf(binding.etAvailableCopies);
        String priceStr = textOf(binding.etPurchasePrice);

        int currentlyBorrowed = editingBook != null ? editingBook.getBorrowedCopies() : 0;

        boolean valid = true;
        String titleErr = InputValidators.validateRequiredName(title, "Book title");
        if (titleErr != null) {
            binding.tilTitle.setError(titleErr);
            valid = false;
        }
        String authorErr = InputValidators.validateRequiredName(author, "Author");
        if (authorErr != null) {
            binding.tilAuthor.setError(authorErr);
            valid = false;
        }
        String isbnErr = InputValidators.validateIsbnOrCatalog(isbn);
        if (isbnErr != null) {
            binding.tilIsbn.setError(isbnErr);
            valid = false;
        }
        String catErr = InputValidators.validateCategory(category);
        if (catErr != null) {
            binding.tilCategory.setError(catErr);
            valid = false;
        }
        String yearErr = InputValidators.validateOptionalPublicationYear(yearStr);
        if (yearErr != null) {
            binding.tilPublicationYear.setError(yearErr);
            valid = false;
        }
        String totalErr = InputValidators.validateTotalCopies(totalStr, currentlyBorrowed);
        if (totalErr != null) {
            binding.tilTotalCopies.setError(totalErr);
            valid = false;
        }

        int parsedTotal = 0;
        if (totalErr == null) {
            parsedTotal = Integer.parseInt(totalStr);
            if (editingBook == null) {
                String availErr = InputValidators.validateAvailableCopies(availStr, parsedTotal);
                if (availErr != null) {
                    binding.tilAvailableCopies.setError(availErr);
                    valid = false;
                }
            }
        }

        String priceErr = InputValidators.validateNonNegativeAmount(priceStr, "Purchase price");
        if (priceErr != null) {
            binding.tilPurchasePrice.setError(priceErr);
            valid = false;
        }

        if (!valid) {
            return;
        }

        Book book = editingBook != null ? editingBook : new Book();
        book.setTitle(title);
        book.setAuthor(author);
        book.setIsbnOrCatalog(isbn);
        book.setCategory(category);
        book.setPublicationYear(yearStr.isEmpty() ? null : Integer.parseInt(yearStr));
        book.setTotalCopies(parsedTotal);
        if (editingBook == null) {
            book.setAvailableCopies(Integer.parseInt(availStr));
        } else {
            book.setAvailableCopies(
                    InventoryRules.computeAvailableCopiesAfterTotalChange(parsedTotal, currentlyBorrowed));
        }
        book.setPurchasePrice(Double.parseDouble(priceStr));

        setLoading(true);
        repository.saveBook(book, getActingUid(), new ResultCallback<String>() {
            @Override
            public void onSuccess(String id) {
                setLoading(false);
                Toast.makeText(BookFormActivity.this,
                        editingBook != null ? "Book updated." : "Book added to catalog.",
                        Toast.LENGTH_SHORT).show();
                finish();
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
            }
        });
    }

    private void clearErrors() {
        binding.tilTitle.setError(null);
        binding.tilAuthor.setError(null);
        binding.tilIsbn.setError(null);
        binding.tilCategory.setError(null);
        binding.tilPublicationYear.setError(null);
        binding.tilTotalCopies.setError(null);
        binding.tilAvailableCopies.setError(null);
        binding.tilPurchasePrice.setError(null);
        binding.tvBookFormError.setVisibility(View.GONE);
    }

    private void showError(String message) {
        binding.tvBookFormError.setText(message);
        binding.tvBookFormError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressBookForm.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSaveBook.setEnabled(!loading);
    }

    private String textOf(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
