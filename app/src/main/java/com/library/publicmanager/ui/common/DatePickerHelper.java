package com.library.publicmanager.ui.common;

import androidx.fragment.app.FragmentManager;

import com.google.android.material.datepicker.MaterialDatePicker;
import com.library.publicmanager.domain.InputValidators;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;

/**
 * Material DatePicker helper that reads and outputs ISO-8601 {@code yyyy-MM-dd} dates in UTC
 * so calendar day selections never shift across device timezones.
 */
public final class DatePickerHelper {

    public interface OnDateSelectedListener {
        void onDateSelected(String isoDate);
    }

    private DatePickerHelper() {
    }

    public static void showDatePicker(
            FragmentManager fragmentManager,
            String title,
            String initialIsoDate,
            OnDateSelectedListener listener) {
        LocalDate initial = InputValidators.parseIsoDate(initialIsoDate);
        long selectionMillis = initial != null
                ? initial.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
                : MaterialDatePicker.todayInUtcMilliseconds();

        MaterialDatePicker<Long> picker = MaterialDatePicker.Builder.datePicker()
                .setTitleText(title)
                .setSelection(selectionMillis)
                .build();

        picker.addOnPositiveButtonClickListener(selection -> {
            if (selection != null) {
                LocalDate picked = Instant.ofEpochMilli(selection).atZone(ZoneOffset.UTC).toLocalDate();
                listener.onDateSelected(picked.toString());
            }
        });
        picker.show(fragmentManager, "date_picker_" + title.hashCode());
    }
}
