package com.library.publicmanager.ui.loans;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;

import com.google.firebase.firestore.ListenerRegistration;
import com.library.publicmanager.data.AdminRepository;
import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.ActivityCheckoutBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.domain.InventoryRules;
import com.library.publicmanager.ui.common.BaseApprovedActivity;
import com.library.publicmanager.ui.common.DatePickerHelper;
import com.library.publicmanager.ui.common.UiFormatters;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Records a new loan by pairing an active visitor and an available book inside
 * an atomic Firestore transaction.
 */
public class CheckoutActivity extends BaseApprovedActivity {

    public static final String EXTRA_VISITOR_ID = "extra_visitor_id";
    public static final String EXTRA_BOOK_ID = "extra_book_id";

    private ActivityCheckoutBinding binding;
    private LibraryRepository repository;
    private AdminRepository adminRepository;

    private final List<Visitor> activeVisitors = new ArrayList<>();
    private final List<Book> availableBooks = new ArrayList<>();

    private Visitor selectedVisitor;
    private Book selectedBook;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    private String preselectedVisitorId;
    private String preselectedBookId;
    private ListenerRegistration visitorsReg;
    private ListenerRegistration booksReg;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCheckoutBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        repository = new LibraryRepository();
        adminRepository = new AdminRepository();

        preselectedVisitorId = getIntent().getStringExtra(EXTRA_VISITOR_ID);
        preselectedBookId = getIntent().getStringExtra(EXTRA_BOOK_ID);

        LocalDate today = LocalDate.now();
        binding.etCheckoutDate.setText(today.toString());
        binding.etDueDate.setText(today.plusDays(LendingConfig.DEFAULT_LOAN_DAYS).toString());

        binding.etCheckoutDate.setOnClickListener(v ->
                DatePickerHelper.showDatePicker(
                        getSupportFragmentManager(),
                        "Select Checkout Date",
                        textOf(binding.etCheckoutDate),
                        iso -> {
                            binding.etCheckoutDate.setText(iso);
                            LocalDate parsed = InputValidators.parseIsoDate(iso);
                            if (parsed != null) {
                                binding.etDueDate.setText(parsed.plusDays(lendingConfig.getDefaultLoanDays()).toString());
                            }
                            updatePolicySummary();
                        }));

        binding.etDueDate.setOnClickListener(v ->
                DatePickerHelper.showDatePicker(
                        getSupportFragmentManager(),
                        "Select Due Date",
                        textOf(binding.etDueDate),
                        iso -> {
                            binding.etDueDate.setText(iso);
                            updatePolicySummary();
                        }));

        binding.btnSelectVisitor.setOnClickListener(v -> showVisitorPicker());
        binding.btnSelectBook.setOnClickListener(v -> showBookPicker());
        binding.btnSubmitCheckout.setOnClickListener(v -> submitCheckout());

        loadConfigAndLists();
    }

    private void loadConfigAndLists() {
        adminRepository.fetchLendingConfig(new ResultCallback<LendingConfig>() {
            @Override
            public void onSuccess(LendingConfig result) {
                lendingConfig = result;
                LocalDate checkout = InputValidators.parseIsoDate(textOf(binding.etCheckoutDate));
                if (checkout != null) {
                    binding.etDueDate.setText(checkout.plusDays(result.getDefaultLoanDays()).toString());
                }
                updatePolicySummary();
            }

            @Override
            public void onError(String message) {
                updatePolicySummary();
            }
        });

        visitorsReg = repository.observeVisitors(new LibraryRepository.ListListener<Visitor>() {
            @Override
            public void onDataChanged(List<Visitor> items) {
                activeVisitors.clear();
                for (Visitor v : items) {
                    if (!v.isArchived()) {
                        activeVisitors.add(v);
                        if (selectedVisitor == null && preselectedVisitorId != null && preselectedVisitorId.equals(v.getId())) {
                            setSelectedVisitor(v);
                        }
                    }
                }
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });

        booksReg = repository.observeBooks(new LibraryRepository.ListListener<Book>() {
            @Override
            public void onDataChanged(List<Book> items) {
                availableBooks.clear();
                for (Book b : items) {
                    if (!b.isArchived() && b.getAvailableCopies() > 0) {
                        availableBooks.add(b);
                        if (selectedBook == null && preselectedBookId != null && preselectedBookId.equals(b.getId())) {
                            setSelectedBook(b);
                        }
                    }
                }
            }

            @Override
            public void onError(String message) {
                showError(message);
            }
        });
    }

    private void showVisitorPicker() {
        if (activeVisitors.isEmpty()) {
            showError("No active visitors available. Register or restore a visitor first.");
            return;
        }
        showSearchablePicker("Select Visitor", activeVisitors, v ->
                v.getFullName() + " (" + v.getPhone() + ")", this::setSelectedVisitor);
    }

    private void showBookPicker() {
        if (availableBooks.isEmpty()) {
            showError("No available books in stock right now.");
            return;
        }
        showSearchablePicker("Select Available Book", availableBooks, b ->
                String.format(Locale.US, "%s — %s (%d avail)",
                        b.getTitle(), b.getIsbnOrCatalog(), b.getAvailableCopies()),
                this::setSelectedBook);
    }

    private interface LabelFormatter<T> {
        String label(T item);
    }

    private interface ItemPickedListener<T> {
        void onPicked(T item);
    }

    private <T> void showSearchablePicker(
            String title,
            List<T> sourceItems,
            LabelFormatter<T> formatter,
            ItemPickedListener<T> onPicked) {
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout container = new LinearLayout(this);
        container.setOrientation(LinearLayout.VERTICAL);
        container.setPadding(pad, pad / 2, pad, 0);

        EditText searchInput = new EditText(this);
        searchInput.setHint("Type to filter...");
        container.addView(searchInput);

        ListView listView = new ListView(this);
        container.addView(listView);

        List<T> filteredItems = new ArrayList<>(sourceItems);
        List<String> labels = new ArrayList<>();
        for (T item : filteredItems) {
            labels.add(formatter.label(item));
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels);
        listView.setAdapter(adapter);

        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle(title)
                .setView(container)
                .setNegativeButton("Cancel", null)
                .create();

        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                String q = s != null ? s.toString().trim().toLowerCase(Locale.ROOT) : "";
                filteredItems.clear();
                labels.clear();
                for (T item : sourceItems) {
                    String label = formatter.label(item);
                    if (q.isEmpty() || label.toLowerCase(Locale.ROOT).contains(q)) {
                        filteredItems.add(item);
                        labels.add(label);
                    }
                }
                adapter.notifyDataSetChanged();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        listView.setOnItemClickListener((parent, view, position, id) -> {
            T picked = filteredItems.get(position);
            dialog.dismiss();
            onPicked.onPicked(picked);
        });

        dialog.show();
    }

    private void setSelectedVisitor(Visitor visitor) {
        this.selectedVisitor = visitor;
        binding.tvSelectedVisitor.setText(visitor.getFullName() + "\n" + visitor.getEmail() + " • " + visitor.getPhone());
        binding.tvCheckoutError.setVisibility(View.GONE);
    }

    private void setSelectedBook(Book book) {
        this.selectedBook = book;
        String symbol = UiFormatters.currencySymbol(lendingConfig);
        binding.tvSelectedBook.setText(String.format(Locale.US,
                "%s\nAuthor: %s • Catalog: %s\nAvailable: %d / %d • Purchase Price: %s",
                book.getTitle(),
                book.getAuthor(),
                book.getIsbnOrCatalog(),
                book.getAvailableCopies(),
                book.getTotalCopies(),
                UiFormatters.formatMoney(book.getPurchasePrice(), symbol)));
        binding.tvCheckoutError.setVisibility(View.GONE);
        updatePolicySummary();
    }

    private void updatePolicySummary() {
        String checkoutStr = textOf(binding.etCheckoutDate);
        String dueStr = textOf(binding.etDueDate);
        LocalDate checkout = InputValidators.parseIsoDate(checkoutStr);
        LocalDate due = InputValidators.parseIsoDate(dueStr);
        long days = (checkout != null && due != null) ? ChronoUnit.DAYS.between(checkout, due) : lendingConfig.getDefaultLoanDays();

        String symbol = UiFormatters.currencySymbol(lendingConfig);
        String priceLine = selectedBook != null
                ? UiFormatters.formatMoney(selectedBook.getPurchasePrice(), symbol) + " (catalog reference only)"
                : "Select a book";

        binding.tvCheckoutPolicySummary.setText(String.format(Locale.US,
                "Loan duration: %d day(s)\nDaily overdue estimate rate: %s/day (if returned after due date)\nBook purchase price: %s",
                Math.max(0, days),
                UiFormatters.formatMoney(lendingConfig.getDailyOverdueRate(), symbol),
                priceLine));
    }

    private void submitCheckout() {
        binding.tilCheckoutDate.setError(null);
        binding.tilDueDate.setError(null);
        binding.tvCheckoutError.setVisibility(View.GONE);

        String checkoutDate = textOf(binding.etCheckoutDate);
        String dueDate = textOf(binding.etDueDate);

        String validationError = InventoryRules.validateCheckoutEligibility(
                selectedVisitor,
                selectedBook,
                checkoutDate,
                dueDate);
        if (validationError != null) {
            showError(validationError);
            return;
        }

        setLoading(true);
        repository.checkoutBook(
                selectedVisitor.getId(),
                selectedBook.getId(),
                checkoutDate,
                dueDate,
                textOf(binding.etLoanNotes),
                lendingConfig,
                getActingUid(),
                new ResultCallback<String>() {
                    @Override
                    public void onSuccess(String loanId) {
                        setLoading(false);
                        Toast.makeText(CheckoutActivity.this,
                                "Loan recorded and book inventory updated.",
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

    private void showError(String message) {
        binding.tvCheckoutError.setText(message);
        binding.tvCheckoutError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressCheckout.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSubmitCheckout.setEnabled(!loading);
    }

    private String textOf(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }

    @Override
    protected void onDestroy() {
        if (visitorsReg != null) {
            visitorsReg.remove();
        }
        if (booksReg != null) {
            booksReg.remove();
        }
        super.onDestroy();
    }
}
