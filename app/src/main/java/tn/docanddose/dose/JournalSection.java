package tn.docanddose.dose;

import android.content.Context;
import android.database.Cursor;
import android.graphics.Typeface;
import android.util.AttributeSet;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import tn.docanddose.R;
import tn.docanddose.data.AppDatabase;

public final class JournalSection extends LinearLayout {
    private static final int DAYS = 7;

    private final RadioGroup week;
    private final TextView dateHeading;
    private final TextView empty;
    private final LinearLayout entries;
    private final Date[] dates = new Date[DAYS];
    private final String[] dateKeys = new String[DAYS];
    private final Map<String, List<String>> confirmed = new HashMap<>();
    private String selectedDate;
    private String lastToday;

    public JournalSection(Context context, AttributeSet attrs) {
        super(context, attrs);
        setOrientation(VERTICAL);
        inflate(context, R.layout.journal_section, this);
        week = findViewById(R.id.journal_week);
        dateHeading = findViewById(R.id.journal_date);
        empty = findViewById(R.id.journal_empty);
        entries = findViewById(R.id.journal_entries);
        for (int i = 0; i < DAYS; i++) {
            RadioButton day = (RadioButton) inflate(context, R.layout.journal_day, null);
            day.setId(View.generateViewId());
            week.addView(day);
        }
        week.setOnCheckedChangeListener((group, id) -> {
            View day = group.findViewById(id);
            if (day != null) {
                int index = group.indexOfChild(day);
                selectedDate = dateKeys[index];
                showDay(index);
            }
        });
    }

    public String getSelectedDate() {
        return selectedDate;
    }

    public void restoreSelectedDate(String date) {
        selectedDate = date;
    }

    public void refresh() {
        SimpleDateFormat keyFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        Calendar day = Calendar.getInstance();
        day.add(Calendar.DAY_OF_MONTH, 1 - DAYS);
        for (int i = 0; i < DAYS; i++) {
            dates[i] = day.getTime();
            dateKeys[i] = keyFormat.format(dates[i]);
            day.add(Calendar.DAY_OF_MONTH, 1);
        }

        String today = dateKeys[DAYS - 1];
        int selectedIndex = DAYS - 1;
        if (selectedDate != null && !selectedDate.equals(lastToday)) {
            for (int i = 0; i < DAYS; i++) {
                if (selectedDate.equals(dateKeys[i])) {
                    selectedIndex = i;
                    break;
                }
            }
        }
        lastToday = today;
        readConfirmedDoses();

        DateFormat fullDate = DateFormat.getDateInstance(DateFormat.FULL, Locale.FRENCH);
        SimpleDateFormat shortDay = new SimpleDateFormat("EEE\nd", Locale.FRENCH);
        for (int i = 0; i < DAYS; i++) {
            RadioButton button = (RadioButton) week.getChildAt(i);
            List<String> doses = confirmed.get(dateKeys[i]);
            int count = doses == null ? 0 : doses.size();
            String countLabel = getResources().getQuantityString(R.plurals.journal_dose_count, count, count);
            button.setText(getContext().getString(R.string.journal_day_cell, shortDay.format(dates[i]), count));
            button.setContentDescription(
                    getContext().getString(R.string.journal_day_description, fullDate.format(dates[i]), countLabel));
        }

        int selectedId = week.getChildAt(selectedIndex).getId();
        if (week.getCheckedRadioButtonId() == selectedId) {
            selectedDate = dateKeys[selectedIndex];
            showDay(selectedIndex);
        } else {
            week.check(selectedId);
        }
    }

    private void readConfirmedDoses() {
        confirmed.clear();
        String query = "SELECT l.dose_date, m.name, l.units_consumed FROM dose_logs l "
                + "JOIN medications m ON m.id = l.medication_id "
                + "WHERE l.confirmed = 1 AND l.dose_date BETWEEN ? AND ? "
                + "ORDER BY l.dose_date, m.name COLLATE NOCASE, m.id";
        try (Cursor cursor = AppDatabase.getInstance(getContext()).getReadableDatabase()
                .rawQuery(query, new String[]{dateKeys[0], dateKeys[DAYS - 1]})) {
            while (cursor.moveToNext()) {
                int units = cursor.getInt(2);
                String unitsLabel = getResources().getQuantityString(R.plurals.journal_units, units, units);
                String entry = getContext().getString(R.string.journal_entry, cursor.getString(1), unitsLabel);
                confirmed.computeIfAbsent(cursor.getString(0), key -> new ArrayList<>()).add(entry);
            }
        }
    }

    private void showDay(int index) {
        dateHeading.setText(DateFormat.getDateInstance(DateFormat.FULL, Locale.FRENCH).format(dates[index]));
        entries.removeAllViews();
        List<String> doses = confirmed.get(dateKeys[index]);
        empty.setVisibility(doses == null ? View.VISIBLE : View.GONE);
        entries.setVisibility(doses == null ? View.GONE : View.VISIBLE);
        if (doses == null) {
            return;
        }
        for (String entry : doses) {
            TextView row = new TextView(getContext());
            row.setText(entry);
            row.setTypeface(Typeface.create("sans-serif-medium", Typeface.NORMAL));
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setTextColor(getContext().getColor(R.color.ink));
            row.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
            int padding = Math.round(14 * getResources().getDisplayMetrics().density);
            row.setPadding(0, padding, 0, padding);
            entries.addView(row, new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        }
    }
}
