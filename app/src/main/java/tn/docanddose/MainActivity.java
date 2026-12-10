package tn.docanddose;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import tn.docanddose.auth.AccountSession;
import tn.docanddose.data.AppDatabase;
import tn.docanddose.doc.AppointmentDao;
import tn.docanddose.doc.DocSection;
import tn.docanddose.dose.DoseSection;
import tn.docanddose.dose.JournalSection;

public class MainActivity extends Activity {
    private DoseSection dose;
    private DocSection doc;
    private JournalSection journal;
    private RadioGroup selector;
    private AppointmentDao appointments;
    private boolean clockReceiverRegistered;
    private final BroadcastReceiver clockChanges = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            if (Intent.ACTION_TIME_TICK.equals(intent.getAction())) {
                refreshNextAppointment();
                if (selector.getCheckedRadioButtonId() == R.id.doc_tab) {
                    doc.refresh();
                }
            } else {
                refreshDashboard();
            }
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (AccountSession.accountId(this) <= 0) {
            AccountSession.openLogin(this);
            return;
        }
        AppDatabase.getInstance(this).getWritableDatabase();
        appointments = new AppointmentDao(this);
        setContentView(R.layout.activity_main);
        dose = findViewById(R.id.dose_section);
        doc = findViewById(R.id.doc_section);
        journal = findViewById(R.id.journal_section);
        if (state != null) {
            journal.restoreSelectedDate(state.getString("journal_date"));
        }
        dose.setProgressListener(this::showDoseProgress);
        selector = findViewById(R.id.module_selector);
        findViewById(R.id.dashboard_account).setOnClickListener(v -> showAccount());
        findViewById(R.id.dashboard_next_appointment).setOnClickListener(v -> selector.check(R.id.doc_tab));
        selector.setOnCheckedChangeListener((group, id) -> showSection(id));
        selector.check(state == null ? R.id.dose_tab : state.getInt("tab", R.id.dose_tab));
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (selector == null) {
            return;
        }
        IntentFilter filter = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        filter.addAction(Intent.ACTION_TIME_TICK);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(clockChanges, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(clockChanges, filter);
        }
        clockReceiverRegistered = true;
        refreshDashboard();
    }

    @Override
    protected void onPause() {
        if (clockReceiverRegistered) {
            unregisterReceiver(clockChanges);
            clockReceiverRegistered = false;
        }
        super.onPause();
    }

    private void showAccount() {
        new AlertDialog.Builder(this)
                .setTitle(R.string.auth_account)
                .setMessage(AccountSession.email(this))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.auth_sign_out, (dialog, which) -> AccountSession.signOut(this))
                .show();
    }

    private void refreshDashboard() {
        TextView date = findViewById(R.id.dashboard_date);
        date.setText(DateFormat.getDateInstance(DateFormat.FULL, Locale.FRENCH).format(new Date()));
        refreshNextAppointment();
        showSection(selector.getCheckedRadioButtonId());
    }

    private void refreshNextAppointment() {
        AppointmentDao.Appointment next = appointments.getNextUpcoming();
        TextView details = findViewById(R.id.dashboard_appointment_details);
        if (next == null) {
            details.setText(R.string.doc_empty);
            return;
        }
        String displayDate = next.date;
        try {
            Date date = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT).parse(next.date);
            if (date != null) {
                displayDate = new SimpleDateFormat("d MMMM", Locale.FRENCH).format(date);
            }
        } catch (ParseException ignored) {
            // Keep the stored date visible if it cannot be formatted.
        }
        details.setText(getString(R.string.dashboard_appointment_details, next.doctor, displayDate, next.time));
    }

    private void showDoseProgress(int confirmed, int total) {
        TextView status = findViewById(R.id.dashboard_dose_status);
        ProgressBar progress = findViewById(R.id.dashboard_dose_progress);
        status.setText(total == 0
                ? getString(R.string.dashboard_no_doses)
                : getString(R.string.dashboard_dose_status, confirmed, total));
        progress.setMax(Math.max(1, total));
        progress.setProgress(confirmed);
        progress.setVisibility(total == 0 ? View.GONE : View.VISIBLE);
    }

    private void showSection(int id) {
        boolean showDoc = id == R.id.doc_tab;
        boolean showJournal = id == R.id.journal_tab;
        doc.setVisibility(showDoc ? View.VISIBLE : View.GONE);
        journal.setVisibility(showJournal ? View.VISIBLE : View.GONE);
        dose.setVisibility(showDoc || showJournal ? View.GONE : View.VISIBLE);
        findViewById(R.id.dashboard_progress_group).setVisibility(showJournal ? View.GONE : View.VISIBLE);
        findViewById(R.id.dashboard_next_appointment).setVisibility(showJournal ? View.GONE : View.VISIBLE);
        if (showJournal) {
            journal.refresh();
            return;
        }
        dose.refresh();
        if (showDoc) {
            doc.refresh();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        if (selector != null) {
            state.putInt("tab", selector.getCheckedRadioButtonId());
            state.putString("journal_date", journal.getSelectedDate());
        }
    }
}
