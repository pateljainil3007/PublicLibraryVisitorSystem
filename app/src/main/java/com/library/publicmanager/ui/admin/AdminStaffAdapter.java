package com.library.publicmanager.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.data.model.UserRole;
import com.library.publicmanager.databinding.ItemStaffAccountBinding;
import com.library.publicmanager.ui.common.UiFormatters;

import java.util.ArrayList;
import java.util.List;

/**
 * RecyclerView adapter displaying registered users, their role badge, and the Change Role button.
 */
public class AdminStaffAdapter extends RecyclerView.Adapter<AdminStaffAdapter.StaffViewHolder> {

    public interface StaffActionListener {
        void onChangeRoleClicked(StaffAccount account);
    }

    private final List<StaffAccount> items = new ArrayList<>();
    private final String currentAdminUid;
    private final StaffActionListener listener;

    public AdminStaffAdapter(String currentAdminUid, StaffActionListener listener) {
        this.currentAdminUid = currentAdminUid;
        this.listener = listener;
    }

    public void submitList(List<StaffAccount> accounts) {
        items.clear();
        if (accounts != null) {
            items.addAll(accounts);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public StaffViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemStaffAccountBinding binding = ItemStaffAccountBinding.inflate(
                LayoutInflater.from(parent.getContext()),
                parent,
                false);
        return new StaffViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull StaffViewHolder holder, int position) {
        holder.bind(items.get(position));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    final class StaffViewHolder extends RecyclerView.ViewHolder {

        private final ItemStaffAccountBinding binding;

        StaffViewHolder(ItemStaffAccountBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(StaffAccount account) {
            String displayName = (account.getDisplayName() != null && !account.getDisplayName().trim().isEmpty())
                    ? account.getDisplayName()
                    : "—";
            binding.tvStaffInitial.setText(UiFormatters.extractInitials(displayName));
            binding.tvStaffName.setText(displayName);
            binding.tvStaffEmail.setText(account.getEmail() != null ? account.getEmail() : "");

            UserRole role = account.getUserRole();
            switch (role) {
                case ADMIN:
                    UiFormatters.styleBadge(binding.tvRoleBadge, role.getBadgeText(),
                            R.color.status_info_bg, R.color.status_info_fg);
                    break;
                case STAFF:
                    UiFormatters.styleBadge(binding.tvRoleBadge, role.getBadgeText(),
                            R.color.status_success_bg, R.color.status_success_fg);
                    break;
                case REVOKED:
                    UiFormatters.styleBadge(binding.tvRoleBadge, role.getBadgeText(),
                            R.color.status_error_bg, R.color.status_error_fg);
                    break;
                case PENDING:
                default:
                    UiFormatters.styleBadge(binding.tvRoleBadge, role.getBadgeText(),
                            R.color.status_warning_bg, R.color.status_warning_fg);
                    break;
            }

            boolean isSelf = currentAdminUid != null && currentAdminUid.equals(account.getUid());
            binding.tvYouTag.setVisibility(isSelf ? View.VISIBLE : View.GONE);
            binding.btnChangeRole.setVisibility(isSelf ? View.GONE : View.VISIBLE);
            binding.btnChangeRole.setOnClickListener(v -> {
                if (!isSelf && listener != null) {
                    listener.onChangeRoleClicked(account);
                }
            });
        }
    }
}
