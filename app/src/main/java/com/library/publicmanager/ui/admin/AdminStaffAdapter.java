package com.library.publicmanager.ui.admin;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.library.publicmanager.R;
import com.library.publicmanager.data.model.StaffAccount;
import com.library.publicmanager.databinding.ItemStaffAccountBinding;
import com.library.publicmanager.ui.common.UiFormatters;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * RecyclerView adapter displaying staff accounts and admin approval/revocation controls.
 */
public class AdminStaffAdapter extends RecyclerView.Adapter<AdminStaffAdapter.StaffViewHolder> {

    public interface StaffActionListener {
        void onApprove(StaffAccount account, String targetRole);

        void onReject(StaffAccount account);

        void onRevoke(StaffAccount account);

        void onToggleRole(StaffAccount account, String newRole);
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
            binding.tvStaffName.setText(account.getDisplayName() != null ? account.getDisplayName() : "Unnamed Staff");
            binding.tvStaffEmail.setText(account.getEmail() != null ? account.getEmail() : "");

            boolean isAdminRole = StaffAccount.ROLE_ADMIN.equals(account.getRole());
            UiFormatters.styleBadge(
                    binding.tvRoleBadge,
                    isAdminRole ? "ADMIN" : "STAFF",
                    isAdminRole ? R.color.status_info_bg : R.color.status_neutral_bg,
                    isAdminRole ? R.color.status_info_fg : R.color.status_neutral_fg);

            String status = account.getStatus() != null ? account.getStatus() : StaffAccount.STATUS_PENDING;
            switch (status) {
                case StaffAccount.STATUS_APPROVED:
                    UiFormatters.styleBadge(binding.tvStatusBadge, "APPROVED",
                            R.color.status_success_bg, R.color.status_success_fg);
                    break;
                case StaffAccount.STATUS_REVOKED:
                    UiFormatters.styleBadge(binding.tvStatusBadge, "REVOKED",
                            R.color.status_error_bg, R.color.status_error_fg);
                    break;
                case StaffAccount.STATUS_REJECTED:
                    UiFormatters.styleBadge(binding.tvStatusBadge, "REJECTED",
                            R.color.status_error_bg, R.color.status_error_fg);
                    break;
                default:
                    UiFormatters.styleBadge(binding.tvStatusBadge, "PENDING",
                            R.color.status_warning_bg, R.color.status_warning_fg);
                    break;
            }

            StringBuilder meta = new StringBuilder("Registered: ")
                    .append(UiFormatters.formatTimestamp(account.getCreatedAt()));
            if (account.getReviewedAt() != null) {
                meta.append(" • Reviewed: ")
                        .append(UiFormatters.formatTimestamp(account.getReviewedAt()));
                if (account.getReviewedByEmail() != null) {
                    meta.append(" by ").append(account.getReviewedByEmail());
                }
            }
            binding.tvStaffMeta.setText(meta.toString());

            if (account.getReviewNote() != null && !account.getReviewNote().trim().isEmpty()) {
                binding.tvReviewNote.setText("Note: " + account.getReviewNote());
                binding.tvReviewNote.setVisibility(View.VISIBLE);
            } else {
                binding.tvReviewNote.setVisibility(View.GONE);
            }

            boolean isSelf = currentAdminUid != null && currentAdminUid.equals(account.getUid());
            if (isSelf) {
                binding.layoutActions.setVisibility(View.GONE);
                binding.tvSelfAccountNote.setVisibility(View.VISIBLE);
                return;
            }

            binding.layoutActions.setVisibility(View.VISIBLE);
            binding.tvSelfAccountNote.setVisibility(View.GONE);

            if (StaffAccount.STATUS_PENDING.equals(status)) {
                binding.btnPrimaryAction.setText("Approve Staff");
                binding.btnPrimaryAction.setOnClickListener(v -> listener.onApprove(account, StaffAccount.ROLE_STAFF));

                binding.btnRoleAction.setVisibility(View.VISIBLE);
                binding.btnRoleAction.setText("Approve Admin");
                binding.btnRoleAction.setOnClickListener(v -> listener.onApprove(account, StaffAccount.ROLE_ADMIN));

                binding.btnSecondaryAction.setVisibility(View.VISIBLE);
                binding.btnSecondaryAction.setText("Reject");
                binding.btnSecondaryAction.setOnClickListener(v -> listener.onReject(account));
            } else if (StaffAccount.STATUS_APPROVED.equals(status)) {
                binding.btnPrimaryAction.setText("Revoke Access");
                binding.btnPrimaryAction.setOnClickListener(v -> listener.onRevoke(account));

                binding.btnRoleAction.setVisibility(View.VISIBLE);
                String targetRole = isAdminRole ? StaffAccount.ROLE_STAFF : StaffAccount.ROLE_ADMIN;
                binding.btnRoleAction.setText(isAdminRole ? "Set Staff" : "Set Admin");
                binding.btnRoleAction.setOnClickListener(v -> listener.onToggleRole(account, targetRole));

                binding.btnSecondaryAction.setVisibility(View.GONE);
            } else {
                // Revoked or Rejected -> allow re-approval
                binding.btnPrimaryAction.setText(String.format(Locale.US, "Re-Approve (%s)",
                        isAdminRole ? "Admin" : "Staff"));
                binding.btnPrimaryAction.setOnClickListener(v ->
                        listener.onApprove(account, isAdminRole ? StaffAccount.ROLE_ADMIN : StaffAccount.ROLE_STAFF));

                binding.btnRoleAction.setVisibility(View.VISIBLE);
                binding.btnRoleAction.setText("Approve Staff");
                binding.btnRoleAction.setOnClickListener(v -> listener.onApprove(account, StaffAccount.ROLE_STAFF));

                binding.btnSecondaryAction.setVisibility(View.GONE);
            }
        }
    }
}
