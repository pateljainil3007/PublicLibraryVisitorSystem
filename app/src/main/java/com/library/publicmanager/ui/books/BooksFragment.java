package com.library.publicmanager.ui.books;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.databinding.FragmentBooksBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.main.LibraryViewModel;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Displays searchable library books with availability and archive filters.
 */
public class BooksFragment extends Fragment {

    private FragmentBooksBinding binding;
    private LibraryViewModel viewModel;
    private BookAdapter adapter;

    private final List<Book> allBooks = new ArrayList<>();
    private String searchQuery = "";
    private String filterMode = "active";

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState) {
        binding = FragmentBooksBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        viewModel = new ViewModelProvider(requireActivity()).get(LibraryViewModel.class);

        adapter = new BookAdapter(book -> {
            Intent intent = new Intent(requireContext(), BookDetailActivity.class);
            intent.putExtra(BookDetailActivity.EXTRA_BOOK_ID, book.getId());
            startActivity(intent);
        });

        binding.rvBooks.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.rvBooks.setAdapter(adapter);

        binding.fabAddBook.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), BookFormActivity.class)));
        binding.btnRetryBooks.setOnClickListener(v -> viewModel.retryAllListeners());

        binding.etSearchBooks.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s != null ? s.toString() : "";
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });

        binding.chipGroupBookFilter.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.contains(R.id.chipBooksAvailable)) {
                filterMode = "available";
            } else if (checkedIds.contains(R.id.chipBooksArchived)) {
                filterMode = "archived";
            } else {
                filterMode = "active";
            }
            applyFilters();
        });

        observeViewModel();
    }

    private void observeViewModel() {
        viewModel.getLendingConfig().observe(getViewLifecycleOwner(), adapter::setLendingConfig);

        viewModel.getBooksLoading().observe(getViewLifecycleOwner(), loading ->
                binding.progressBooks.setVisibility(Boolean.TRUE.equals(loading) ? View.VISIBLE : View.GONE));

        viewModel.getBooksError().observe(getViewLifecycleOwner(), err -> {
            if (err != null && !err.isEmpty()) {
                binding.tvBooksError.setText(err);
                binding.layoutBooksError.setVisibility(View.VISIBLE);
            } else {
                binding.layoutBooksError.setVisibility(View.GONE);
            }
        });

        viewModel.getBooks().observe(getViewLifecycleOwner(), books -> {
            allBooks.clear();
            if (books != null) {
                allBooks.addAll(books);
            }
            applyFilters();
        });
    }

    private void applyFilters() {
        String normalized = InputValidators.normalizeText(searchQuery);
        List<Book> filtered = new ArrayList<>();

        for (Book book : allBooks) {
            if ("active".equals(filterMode) && book.isArchived()) {
                continue;
            }
            if ("available".equals(filterMode) && (book.isArchived() || book.getAvailableCopies() <= 0)) {
                continue;
            }
            if ("archived".equals(filterMode) && !book.isArchived()) {
                continue;
            }
            if (!normalized.isEmpty()) {
                boolean matchTitle = book.getTitleNormalized() != null && book.getTitleNormalized().contains(normalized);
                boolean matchAuthor = book.getAuthorNormalized() != null && book.getAuthorNormalized().contains(normalized);
                boolean matchIsbn = book.getIsbnNormalized() != null && book.getIsbnNormalized().contains(normalized);
                boolean matchCategory = book.getCategory() != null
                        && book.getCategory().toLowerCase(Locale.ROOT).contains(normalized);
                if (!matchTitle && !matchAuthor && !matchIsbn && !matchCategory) {
                    continue;
                }
            }
            filtered.add(book);
        }

        adapter.submitList(filtered);
        boolean isLoading = Boolean.TRUE.equals(viewModel.getBooksLoading().getValue());
        binding.tvBooksEmpty.setVisibility(!isLoading && filtered.isEmpty() ? View.VISIBLE : View.GONE);
    }

    @Override
    public void onDestroyView() {
        binding = null;
        super.onDestroyView();
    }
}
