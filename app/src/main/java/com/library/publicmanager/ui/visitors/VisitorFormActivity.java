package com.library.publicmanager.ui.visitors;

import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import com.library.publicmanager.data.LibraryRepository;
import com.library.publicmanager.data.ResultCallback;
import com.library.publicmanager.data.model.Visitor;
import com.library.publicmanager.databinding.ActivityVisitorFormBinding;
import com.library.publicmanager.domain.InputValidators;
import com.library.publicmanager.ui.common.BaseApprovedActivity;
import com.library.publicmanager.ui.common.DatePickerHelper;

import java.time.LocalDate;

/**
 * Form screen to register a new public library visitor or edit an existing visitor record.
 */
public class VisitorFormActivity extends BaseApprovedActivity {

    public static final String EXTRA_VISITOR_ID = "extra_visitor_id";

    private ActivityVisitorFormBinding binding;
    private LibraryRepository repository;
    private Visitor editingVisitor;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityVisitorFormBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        binding.toolbar.setNavigationIcon(androidx.appcompat.R.drawable.abc_ic_ab_back_material);
        binding.toolbar.setNavigationOnClickListener(v -> finish());

        repository = new LibraryRepository();

        binding.btnPickDob.setOnClickListener(v ->
                DatePickerHelper.showDatePicker(
                        getSupportFragmentManager(),
                        "Select Date of Birth",
                        textOf(binding.etDob),
                        isoDate -> binding.etDob.setText(isoDate)));

        binding.btnSaveVisitor.setOnClickListener(v -> attemptSave());

        String visitorId = getIntent().getStringExtra(EXTRA_VISITOR_ID);
        if (visitorId != null && !visitorId.trim().isEmpty()) {
            binding.toolbar.setTitle("Edit Visitor");
            loadVisitor(visitorId);
        } else {
            binding.toolbar.setTitle("Register Visitor");
        }
    }

    private void loadVisitor(String visitorId) {
        setLoading(true);
        repository.getVisitorById(visitorId, new ResultCallback<Visitor>() {
            @Override
            public void onSuccess(Visitor visitor) {
                setLoading(false);
                editingVisitor = visitor;
                binding.etFullName.setText(visitor.getFullName());
                binding.etPhone.setText(visitor.getPhone());
                binding.etDob.setText(visitor.getDateOfBirth());
                binding.etEmail.setText(visitor.getEmail());
                binding.etAddress.setText(visitor.getAddress());
            }

            @Override
            public void onError(String message) {
                setLoading(false);
                showError(message);
                binding.btnSaveVisitor.setEnabled(false);
            }
        });
    }

    private void attemptSave() {
        clearErrors();

        String fullName = textOf(binding.etFullName);
        String phone = textOf(binding.etPhone);
        String dob = textOf(binding.etDob);
        String email = textOf(binding.etEmail);
        String address = textOf(binding.etAddress);

        boolean valid = true;
        String nameError = InputValidators.validateRequiredName(fullName, "Full name");
        if (nameError != null) {
            binding.tilFullName.setError(nameError);
            valid = false;
        }
        String phoneError = InputValidators.validatePhone(phone);
        if (phoneError != null) {
            binding.tilPhone.setError(phoneError);
            valid = false;
        }
        String dobError = InputValidators.validateDateOfBirth(dob, LocalDate.now());
        if (dobError != null) {
            binding.tilDob.setError(dobError);
            valid = false;
        }
        String emailError = InputValidators.validateEmail(email);
        if (emailError != null) {
            binding.tilEmail.setError(emailError);
            valid = false;
        }
        String addressError = InputValidators.validateAddress(address);
        if (addressError != null) {
            binding.tilAddress.setError(addressError);
            valid = false;
        }
        if (!valid) {
            return;
        }

        Visitor visitor = editingVisitor != null ? editingVisitor : new Visitor();
        visitor.setFullName(fullName);
        visitor.setPhone(phone);
        visitor.setDateOfBirth(dob);
        visitor.setEmail(email);
        visitor.setAddress(address);

        setLoading(true);
        repository.saveVisitor(visitor, getActingUid(), new ResultCallback<String>() {
            @Override
            public void onSuccess(String id) {
                setLoading(false);
                Toast.makeText(VisitorFormActivity.this,
                        editingVisitor != null ? "Visitor updated." : "Visitor registered.",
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
        binding.tilFullName.setError(null);
        binding.tilPhone.setError(null);
        binding.tilDob.setError(null);
        binding.tilEmail.setError(null);
        binding.tilAddress.setError(null);
        binding.tvVisitorFormError.setVisibility(View.GONE);
    }

    private void showError(String message) {
        binding.tvVisitorFormError.setText(message);
        binding.tvVisitorFormError.setVisibility(View.VISIBLE);
    }

    private void setLoading(boolean loading) {
        binding.progressVisitorForm.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.btnSaveVisitor.setEnabled(!loading);
    }

    private String textOf(com.google.android.material.textfield.TextInputEditText et) {
        return et.getText() != null ? et.getText().toString().trim() : "";
    }
}
