package tn.docanddose.dose;

import android.app.AlertDialog;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteStatement;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;
import java.util.function.BiConsumer;
import tn.docanddose.data.AppDatabase;
import android.content.Intent;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import tn.docanddose.R;

public final class DoseSection extends FrameLayout {
    private final RecyclerView list;
    private final View empty;
    private final TextView weeklyHighlight;
    private BiConsumer<Integer, Integer> progressListener;

    public DoseSection(Context context, AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.dose_section, this);
        list = findViewById(R.id.dose_list);
        list.setLayoutManager(new LinearLayoutManager(context));
        empty = findViewById(R.id.dose_empty);
        weeklyHighlight = findViewById(R.id.dose_weekly_highlight);
        findViewById(R.id.dose_add).setOnClickListener(view ->
                context.startActivity(new Intent(context, AddMedicationActivity.class)));
    }

    public void setProgressListener(BiConsumer<Integer, Integer> listener) {
        progressListener = listener;
    }

    public void refresh() {
        Calendar day = Calendar.getInstance();
        SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        String displayedDate = dateFormat.format(day.getTime());
        day.add(Calendar.DAY_OF_MONTH, -6);
        String firstDay = dateFormat.format(day.getTime());
        SQLiteDatabase db = AppDatabase.getInstance(getContext()).getReadableDatabase();
        ArrayList<MedicationAdapter.Entry> rows = new ArrayList<>();
        int confirmedCount = 0;
        String query = "SELECT m.name, m.dosage, m.dose_time, m.stock, m.id, COALESCE(l.confirmed, 0), "
                + "m.low_threshold "
                + "FROM medications m LEFT JOIN dose_logs l ON l.medication_id = m.id AND l.dose_date = ? "
                + "ORDER BY m.dose_time, m.id";
        try (Cursor cursor = db.rawQuery(query, new String[]{displayedDate})) {
            while (cursor.moveToNext()) {
                int stock = cursor.getInt(3);
                int threshold = cursor.getInt(6);
                boolean confirmed = cursor.getInt(5) == 1;
                if (confirmed) {
                    confirmedCount++;
                }
                String summary = getContext().getString(R.string.dose_stock_summary, cursor.getString(1), stock);
                rows.add(new MedicationAdapter.Entry(
                        cursor.getLong(4), cursor.getString(0), cursor.getString(2), summary, confirmed,
                        stock <= threshold ? getContext().getString(R.string.dose_low_stock, threshold) : ""));
            }
        }
        refreshWeeklyHighlight(db, firstDay, displayedDate);
        list.setAdapter(new MedicationAdapter(rows,
                id -> confirmDose(id, displayedDate), id -> undoDose(id, displayedDate)));
        boolean hasItems = !rows.isEmpty();
        empty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        if (progressListener != null) {
            progressListener.accept(confirmedCount, rows.size());
        }
    }

    private void refreshWeeklyHighlight(SQLiteDatabase db, String firstDay, String lastDay) {
        String query = "SELECT m.name, COUNT(*) AS dose_count FROM dose_logs l "
                + "JOIN medications m ON m.id = l.medication_id "
                + "WHERE l.confirmed = 1 AND l.dose_date BETWEEN ? AND ? "
                + "GROUP BY m.id ORDER BY dose_count DESC, m.name COLLATE NOCASE, m.id LIMIT 2";
        try (Cursor cursor = db.rawQuery(query, new String[]{firstDay, lastDay})) {
            if (!cursor.moveToFirst()) {
                weeklyHighlight.setVisibility(View.GONE);
                return;
            }
            String name = cursor.getString(0);
            int count = cursor.getInt(1);
            boolean tied = cursor.moveToNext() && cursor.getInt(1) == count;
            String summary = getResources().getQuantityString(R.plurals.dose_weekly_confirmed, count, count);
            weeklyHighlight.setText(getContext().getString(
                    tied ? R.string.dose_weekly_tied : R.string.dose_weekly_leader, name, summary));
            weeklyHighlight.setVisibility(View.VISIBLE);
        }
    }

    private String today() {
        return new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).format(new Date());
    }

    private void undoDose(long medicationId, String date) {
        if (!date.equals(today())) {
            refresh();
            return;
        }
        SQLiteDatabase db = AppDatabase.getInstance(getContext()).getWritableDatabase();
        boolean restored = false;
        db.beginTransaction();
        try (Cursor log = db.rawQuery(
                "SELECT units_consumed FROM dose_logs WHERE medication_id = ? AND dose_date = ? AND confirmed = 1",
                new String[]{Long.toString(medicationId), date})) {
            if (log.moveToFirst()) {
                int units = log.getInt(0);
                try (SQLiteStatement restore = db.compileStatement(
                        "UPDATE medications SET stock = stock + ? WHERE id = ? AND stock <= ?")) {
                    restore.bindLong(1, units);
                    restore.bindLong(2, medicationId);
                    restore.bindLong(3, Integer.MAX_VALUE - units);
                    restored = restore.executeUpdateDelete() == 1;
                }
                if (restored) {
                    db.execSQL("UPDATE dose_logs SET confirmed = 0, units_consumed = 0 "
                                    + "WHERE medication_id = ? AND dose_date = ?",
                            new Object[]{medicationId, date});
                    db.setTransactionSuccessful();
                }
            }
        } finally {
            db.endTransaction();
        }
        if (!restored) {
            Toast.makeText(getContext(), R.string.dose_undo_failed, Toast.LENGTH_SHORT).show();
        }
        refresh();
    }

    private void confirmDose(long medicationId, String date) {
        if (!date.equals(today())) {
            refresh();
            return;
        }
        SQLiteDatabase db = AppDatabase.getInstance(getContext()).getWritableDatabase();
        boolean confirmed;
        String shortage = null;
        db.beginTransaction();
        try (SQLiteStatement deduct = db.compileStatement(
                "UPDATE medications SET stock = stock - units_per_dose "
                        + "WHERE id = ? AND stock >= units_per_dose AND NOT EXISTS ("
                        + "SELECT 1 FROM dose_logs WHERE medication_id = medications.id "
                        + "AND dose_date = ? AND confirmed = 1)")) {
            deduct.bindLong(1, medicationId);
            deduct.bindString(2, date);
            confirmed = deduct.executeUpdateDelete() == 1;
            if (confirmed) {
                db.execSQL("INSERT OR REPLACE INTO dose_logs "
                                + "(medication_id, dose_date, confirmed, units_consumed) "
                                + "SELECT id, ?, 1, units_per_dose FROM medications WHERE id = ?",
                        new Object[]{date, medicationId});
                db.setTransactionSuccessful();
            } else {
                shortage = stockShortageMessage(db, medicationId, date);
            }
        } finally {
            db.endTransaction();
        }
        refresh();
        if (shortage != null) {
            new AlertDialog.Builder(getContext())
                    .setTitle(R.string.dose_insufficient_stock)
                    .setMessage(shortage)
                    .setPositiveButton(android.R.string.ok, null)
                    .show();
        } else if (!confirmed) {
            Toast.makeText(getContext(), R.string.dose_confirmation_unavailable, Toast.LENGTH_SHORT).show();
        }
    }

    private String stockShortageMessage(SQLiteDatabase db, long medicationId, String date) {
        String query = "SELECT stock, units_per_dose FROM medications "
                + "WHERE id = ? AND stock < units_per_dose AND NOT EXISTS ("
                + "SELECT 1 FROM dose_logs WHERE medication_id = medications.id "
                + "AND dose_date = ? AND confirmed = 1)";
        try (Cursor cursor = db.rawQuery(query, new String[]{Long.toString(medicationId), date})) {
            return cursor.moveToFirst()
                    ? getContext().getString(R.string.dose_insufficient_stock_details, cursor.getInt(0), cursor.getInt(1))
                    : null;
        }
    }
}

