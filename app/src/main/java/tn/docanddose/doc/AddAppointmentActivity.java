package tn.docanddose.doc;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.app.TimePickerDialog;
import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import java.text.ParsePosition;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

import tn.docanddose.R;
import tn.docanddose.auth.AccountSession;

public final class AddAppointmentActivity extends Activity {
    public static final String EXTRA_ID = "appointment_id";

    private EditText doctor, specialty, date, time, location, notes;
    private TextView formError;
    private AppointmentDao dao;
    private long editId = -1;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (AccountSession.accountId(this) <= 0) {
            AccountSession.openLogin(this);
            return;
        }
        setContentView(R.layout.doc_form);
        dao = new AppointmentDao(this);

        doctor = findViewById(R.id.doc_field_doctor);
        specialty = findViewById(R.id.doc_field_specialty);
        date = findViewById(R.id.doc_field_date);
        time = findViewById(R.id.doc_field_time);
        location = findViewById(R.id.doc_field_location);
        notes = findViewById(R.id.doc_field_notes);
        formError = findViewById(R.id.doc_form_error);

        date.setOnClickListener(v -> pickDate());
        time.setOnClickListener(v -> pickTime());
        findViewById(R.id.doc_save).setOnClickListener(v -> save());
        findViewById(R.id.doc_cancel).setOnClickListener(v -> finish());

        editId = getIntent().getLongExtra(EXTRA_ID, -1);
        if (editId != -1) {
            AppointmentDao.Appointment a = dao.getById(editId);
            if (a == null) {
                finish();
                return;
            }
            ((TextView) findViewById(R.id.doc_title)).setText(R.string.doc_edit);
            // On rotation, Android restores the typed text itself, so prefill only on first creation.
            if (state == null) {
                doctor.setText(a.doctor);
                specialty.setText(a.specialty);
                date.setText(a.date);
                time.setText(a.time);
                location.setText(a.location == null ? "" : a.location);
                notes.setText(a.notes == null ? "" : a.notes);
            }
            View del = findViewById(R.id.doc_delete);
            del.setVisibility(View.VISIBLE);
            del.setOnClickListener(v -> new AlertDialog.Builder(this)
                    .setTitle(R.string.doc_delete_title)
                    .setMessage(R.string.doc_delete_message)
                    .setNegativeButton(R.string.doc_cancel, null)
                    .setPositiveButton(R.string.doc_delete, (dlg, which) -> {
                        dao.delete(editId);
                        finish();
                    })
                    .show());
        }
    }

    private void pickDate() {
        Calendar c = Calendar.getInstance();
        DatePickerDialog d = new DatePickerDialog(this,
                (view, y, m, day) -> {
                    date.setText(AppointmentDao.isoDate(y, m, day));
                    date.setError(null);
                    formError.setVisibility(View.GONE);
                },
                c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
        d.getDatePicker().setMinDate(c.getTimeInMillis() - 1000);
        d.show();
    }

    private void pickTime() {
        Calendar c = Calendar.getInstance();
        new TimePickerDialog(this,
                (view, h, min) -> {
                    time.setText(AppointmentDao.isoTime(h, min));
                    time.setError(null);
                    formError.setVisibility(View.GONE);
                },
                c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), true).show();
    }

    private static String trim(EditText e) {
        return e.getText().toString().trim();
    }

    private static boolean validIsoDate(String s) {
        SimpleDateFormat f = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        f.setLenient(false);
        ParsePosition p = new ParsePosition(0);
        return s.length() == 10 && f.parse(s, p) != null && p.getIndex() == s.length();
    }

    private static boolean validIsoTime(String s) {
        SimpleDateFormat f = new SimpleDateFormat("HH:mm", Locale.ROOT);
        f.setLenient(false);
        ParsePosition p = new ParsePosition(0);
        return s.length() == 5 && f.parse(s, p) != null && p.getIndex() == s.length();
    }

    private boolean fail(EditText field, int msg) {
        field.setError(getString(msg));
        field.requestFocus();
        formError.setText(msg);
        formError.setVisibility(View.VISIBLE);
        return false;
    }

    private boolean validate() {
        if (trim(doctor).isEmpty()) return fail(doctor, R.string.doc_error_doctor);
        if (trim(specialty).isEmpty()) return fail(specialty, R.string.doc_error_specialty);
        String d = trim(date);
        if (d.isEmpty() || !validIsoDate(d)) return fail(date, R.string.doc_error_date);
        String t = trim(time);
        if (t.isEmpty() || !validIsoTime(t)) return fail(time, R.string.doc_error_time);
        String stamp = d + " " + t;
        String nowStamp = AppointmentDao.todayIso() + " " + AppointmentDao.nowIso();
        if (stamp.compareTo(nowStamp) < 0) return fail(time, R.string.doc_error_past);
        return true;
    }

    private void save() {
        if (!validate()) return; // fields keep their content
        boolean ok;
        if (editId == -1) {
            ok = dao.insert(trim(doctor), trim(specialty), trim(date), trim(time),
                    trim(location), trim(notes)) != -1;
        } else {
            ok = dao.update(editId, trim(doctor), trim(specialty), trim(date), trim(time),
                    trim(location), trim(notes)) == 1;
        }
        if (!ok) {
            Toast.makeText(this, R.string.doc_error_save, Toast.LENGTH_LONG).show();
            return;
        }
        finish();
    }
}
