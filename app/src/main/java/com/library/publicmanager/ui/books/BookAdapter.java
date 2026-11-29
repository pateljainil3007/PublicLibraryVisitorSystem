package com.library.publicmanager.ui.books;

import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.Book;
import com.library.publicmanager.data.model.LendingConfig;
import com.library.publicmanager.databinding.ItemBookBinding;
import com.library.publicmanager.ui.common.UiFormatters;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying library catalog entries with clear copy availability.
 */
public class BookAdapter extends RecyclerView.Adapter<BookAdapter.BookViewHolder> {

    public interface OnBookClickListener {
        void onBookClicked(Book book);
    }

    private final List<Book> items = new ArrayList<>();
    private final OnBookClickListener listener;
    private LendingConfig lendingConfig = LendingConfig.defaults();

    public BookAdapter(OnBookClickListener listener) {
        this.listener = listener;
    }

    public void setLendingConfig(LendingConfig config) {
        if (config != null) {
            this.lendingConfig = config;
            notifyDataSetChanged();
        }
    }

    public void submitList(List<Book> books) {
        items.clear();
        if (books != null) {
            items.addAll(books);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public BookViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemBookBinding binding = ItemBookBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false);
        return new BookViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull BookViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class BookViewHolder extends RecyclerView.ViewHolder {
        private final ItemBookBinding binding;

        BookViewHolder(ItemBookBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Book book) {
            binding.tvBookTitle.setText(book.getTitle());

            StringBuilder authorLine = new StringBuilder(book.getAuthor());
            if (book.getPublicationYear() != null) {
                authorLine.append(" (").append(book.getPublicationYear()).append(")");
            }
            authorLine.append(" • ").append(book.getCategory());
            binding.tvBookAuthor.setText(authorLine.toString());

            String symbol = UiFormatters.currencySymbol(lendingConfig);
            binding.tvBookMeta.setText(String.format(Locale.US,
                    "Catalog/ISBN: %s • Purchase price: %s",
                    book.getIsbnOrCatalog(),
                    UiFormatters.formatMoney(book.getPurchasePrice(), symbol)));

            if (book.isSampleData()) {
                UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                        R.color.sample_badge_bg, R.color.sample_badge_fg);
                binding.tvSampleBadge.setVisibility(View.VISIBLE);
            } else {
                binding.tvSampleBadge.setVisibility(View.GONE);
            }

            if (book.isArchived()) {
                UiFormatters.styleBadge(binding.tvAvailabilityBadge, "ARCHIVED",
                        R.color.status_neutral_bg, R.color.status_neutral_fg);
                binding.viewBookSpine.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(binding.viewBookSpine.getContext(), R.color.status_neutral_fg)));
            } else if (book.getAvailableCopies() > 0) {
                UiFormatters.styleBadge(
                        binding.tvAvailabilityBadge,
                        String.format(Locale.US, "%d / %d AVAIL",
                                book.getAvailableCopies(), book.getTotalCopies()),
                        R.color.status_success_bg,
                        R.color.status_success_fg);
                binding.viewBookSpine.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(binding.viewBookSpine.getContext(), R.color.color_secondary)));
            } else {
                UiFormatters.styleBadge(
                        binding.tvAvailabilityBadge,
                        String.format(Locale.US, "0 / %d OUT", book.getTotalCopies()),
                        R.color.status_warning_bg,
                        R.color.status_warning_fg);
                binding.viewBookSpine.setBackgroundTintList(ColorStateList.valueOf(
                        ContextCompat.getColor(binding.viewBookSpine.getContext(), R.color.status_warning_fg)));
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onBookClicked(book);
                }
            });
        }
    }
}
