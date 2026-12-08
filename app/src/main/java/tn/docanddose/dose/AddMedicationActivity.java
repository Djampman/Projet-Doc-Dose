package tn.docanddose.dose;

import android.app.Activity;
import android.app.TimePickerDialog;
import android.content.ContentValues;
import android.os.Bundle;
import android.widget.Button;
import android.widget.EditText;
import java.util.Locale;
import tn.docanddose.R;
import tn.docanddose.data.AppDatabase;

public final class AddMedicationActivity extends Activity {
    private int hour;
    private int minute;
    private Button time;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.dose_form);
        hour = state == null ? 8 : state.getInt("hour");
        minute = state == null ? 0 : state.getInt("minute");
        time = findViewById(R.id.dose_time);
        updateTime();
        time.setOnClickListener(v -> new TimePickerDialog(this, (picker, h, m) -> {
            hour = h;
            minute = m;
            updateTime();
        }, hour, minute, true).show());
        findViewById(R.id.dose_save).setOnClickListener(v -> save());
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
        if (AppDatabase.getInstance(this).getWritableDatabase().insert("medications", null, values) == -1) {
            android.widget.Toast.makeText(this, "Échec de l’enregistrement", android.widget.Toast.LENGTH_SHORT).show();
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
