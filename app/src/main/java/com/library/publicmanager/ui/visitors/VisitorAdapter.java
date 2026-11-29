package com.library.publicmanager.ui.visitors;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.ItemVisitorBinding;
import com.library.publicmanager.ui.common.UiFormatters;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * RecyclerView adapter for library visitors showing contact details, active loan counts,
 * sample indicators, and archived badges.
 */
public class VisitorAdapter extends RecyclerView.Adapter<VisitorAdapter.VisitorViewHolder> {

    public interface OnVisitorClickListener {
        void onVisitorClicked(Visitor visitor);
    }

    private final List<Visitor> items = new ArrayList<>();
    private final OnVisitorClickListener listener;
    private Map<String, Integer> activeLoanCounts;

    public VisitorAdapter(OnVisitorClickListener listener) {
        this.listener = listener;
    }

    public void submitList(List<Visitor> visitors, Map<String, Integer> activeLoansByVisitorId) {
        items.clear();
        if (visitors != null) {
            items.addAll(visitors);
        }
        this.activeLoanCounts = activeLoansByVisitorId;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VisitorViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemVisitorBinding binding = ItemVisitorBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false);
        return new VisitorViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull VisitorViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class VisitorViewHolder extends RecyclerView.ViewHolder {
        private final ItemVisitorBinding binding;

        VisitorViewHolder(ItemVisitorBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(Visitor visitor) {
            binding.tvVisitorInitial.setText(UiFormatters.extractInitials(visitor.getFullName()));
            binding.tvVisitorName.setText(visitor.getFullName());
            binding.tvVisitorContact.setText(visitor.getEmail() + " • " + visitor.getPhone());

            int activeLoans = 0;
            if (activeLoanCounts != null && visitor.getId() != null) {
                Integer count = activeLoanCounts.get(visitor.getId());
                if (count != null) {
                    activeLoans = count;
                }
            }

            binding.tvVisitorDobAndAddress.setText(
                    "DOB: " + visitor.getDateOfBirth() + " • Active loans: " + activeLoans);

            if (visitor.isSampleData()) {
                UiFormatters.styleBadge(binding.tvSampleBadge, "SAMPLE",
                        R.color.sample_badge_bg, R.color.sample_badge_fg);
                binding.tvSampleBadge.setVisibility(View.VISIBLE);
            } else {
                binding.tvSampleBadge.setVisibility(View.GONE);
            }

            if (visitor.isArchived()) {
                UiFormatters.styleBadge(binding.tvVisitorStatusBadge, "ARCHIVED",
                        R.color.status_neutral_bg, R.color.status_neutral_fg);
            } else {
                UiFormatters.styleBadge(binding.tvVisitorStatusBadge, "ACTIVE",
                        R.color.status_success_bg, R.color.status_success_fg);
            }

            binding.getRoot().setOnClickListener(v -> {
                if (listener != null) {
                    listener.onVisitorClicked(visitor);
                }
            });
        }
    }
}
