package tn.docanddose.dose;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import java.util.Locale;
import tn.docanddose.R;
import tn.docanddose.data.AppDatabase;

public final class AddMedicationActivity extends Activity {
    static final String EXTRA_MEDICATION_ID = "medication_id";

    private boolean editing;
    private long medicationId;
    private int hour;
    private int minute;
    private Button time;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.dose_form);
        editing = getIntent().hasExtra(EXTRA_MEDICATION_ID);
        medicationId = getIntent().getLongExtra(EXTRA_MEDICATION_ID, -1);
        hour = state == null ? 8 : state.getInt("hour");
        minute = state == null ? 0 : state.getInt("minute");
        if (editing) {
            TextView title = findViewById(R.id.dose_form_title);
            title.setText(R.string.dose_edit);
            TextView stockLabel = findViewById(R.id.dose_stock_label);
            stockLabel.setText(R.string.dose_current_stock);
            if (state == null && !loadMedication()) {
                Toast.makeText(this, R.string.dose_missing, Toast.LENGTH_SHORT).show();
                finish();
                return;
            }
            Button delete = findViewById(R.id.dose_delete);
            delete.setVisibility(View.VISIBLE);
            delete.setOnClickListener(v -> confirmDeletion());
        }
        time = findViewById(R.id.dose_time);
        updateTime();
        time.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
            hour = h;
            minute = m;
            updateTime();
        }, hour, minute, true).show());
        findViewById(R.id.dose_save).setOnClickListener(v -> save());
    }

    private void confirmDeletion() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.dose_delete_title)
                .setMessage(R.string.dose_delete_confirmation)
                .setNegativeButton(R.string.dose_cancel, null)
                .setPositiveButton(R.string.dose_delete, (dialog, which) -> deleteMedication())
                .show();
    }

    private void deleteMedication() {
        SQLiteDatabase db = AppDatabase.getInstance(this).getWritableDatabase();
        int deleted = db.delete("medications", "id = ?", new String[]{Long.toString(medicationId)});
        if (deleted == 0) {
            Toast.makeText(this, R.string.dose_missing, Toast.LENGTH_SHORT).show();
        }
        finish();
    }

    private boolean loadMedication() {
        SQLiteDatabase db = AppDatabase.getInstance(this).getReadableDatabase();
        String[] columns = {"name", "dosage", "dose_time", "stock", "units_per_dose", "low_threshold"};
        try (Cursor cursor = db.query("medications", columns, "id = ?",
                new String[]{Long.toString(medicationId)}, null, null, null)) {
            if (!cursor.moveToFirst()) {
                return false;
            }
            fillField(R.id.dose_name, cursor.getString(0));
            fillField(R.id.dose_dosage, cursor.getString(1));
            String savedTime = cursor.getString(2);
            hour = Integer.parseInt(savedTime.substring(0, 2));
            minute = Integer.parseInt(savedTime.substring(3, 5));
            fillField(R.id.dose_stock, cursor.getString(3));
            fillField(R.id.dose_units, cursor.getString(4));
            fillField(R.id.dose_threshold, cursor.getString(5));
            return true;
        }
    }

    private void fillField(int id, String value) {
        EditText input = findViewById(id);
        input.setText(value);
    }

    private String formattedTime() {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    private void updateTime() {
        time.setText("Heure de prise · " + formattedTime());
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("hour", hour);
        state.putInt("minute", minute);
    }

    private void save() {
        ContentValues values = new ContentValues();
        if (!readText(values, "name", R.id.dose_name)
                || !readText(values, "dosage", R.id.dose_dosage)
                || !readNumber(values, "stock", R.id.dose_stock, 0)
                || !readNumber(values, "units_per_dose", R.id.dose_units, 1)
                || !readNumber(values, "low_threshold", R.id.dose_threshold, 0)) return;
        values.put("dose_time", formattedTime());
        SQLiteDatabase db = AppDatabase.getInstance(this).getWritableDatabase();
        boolean saved = editing
                ? db.update("medications", values, "id = ?", new String[]{Long.toString(medicationId)}) == 1
                : db.insert("medications", null, values) != -1;
        if (!saved) {
            Toast.makeText(this, R.string.dose_save_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        finish();
    }

    private boolean readText(ContentValues values, String column, int id) {
        EditText input = findViewById(id);
        String text = input.getText().toString().trim();
        if (text.isEmpty()) {
            input.requestFocus();
            input.setError("Champ obligatoire");
            return false;
        }
        values.put(column, text);
        return true;
    }

    private boolean readNumber(ContentValues values, String column, int id, int minimum) {
        EditText input = findViewById(id);
        try {
            int value = Integer.parseInt(input.getText().toString());
            if (value >= minimum) {
                values.put(column, value);
                return true;
            }
        } catch (NumberFormatException ignored) {
            // Empty or out-of-range entries use the same field error.
        }
        input.requestFocus();
        input.setError("Entier attendu, minimum " + minimum);
        return false;
    }
}
