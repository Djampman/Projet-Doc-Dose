package tn.docanddose;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.RadioGroup;
import android.widget.TextView;

import java.text.DateFormat;
import java.util.Date;
import java.util.Locale;

import tn.docanddose.data.AppDatabase;
import tn.docanddose.doc.DocSection;
import tn.docanddose.dose.DoseSection;

public class MainActivity extends Activity {
    private DoseSection dose;
    private DocSection doc;
    private RadioGroup selector;
    private final BroadcastReceiver clockChanges = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            refreshDashboard();
        }
    };

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        AppDatabase.getInstance(this).getWritableDatabase();
        setContentView(R.layout.activity_main);
        dose = findViewById(R.id.dose_section);
        doc = findViewById(R.id.doc_section);
        selector = findViewById(R.id.module_selector);
        selector.setOnCheckedChangeListener((group, id) -> showSection(id));
        selector.check(state == null ? R.id.dose_tab : state.getInt("tab", R.id.dose_tab));
    }

    @Override
    protected void onResume() {
        super.onResume();
        IntentFilter filter = new IntentFilter(Intent.ACTION_DATE_CHANGED);
        filter.addAction(Intent.ACTION_TIME_CHANGED);
        filter.addAction(Intent.ACTION_TIMEZONE_CHANGED);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(clockChanges, filter, Context.RECEIVER_NOT_EXPORTED);
        } else {
            registerReceiver(clockChanges, filter);
        }
        refreshDashboard();
    }

    @Override
    protected void onPause() {
        unregisterReceiver(clockChanges);
        super.onPause();
    }

    private void refreshDashboard() {
        TextView date = findViewById(R.id.dashboard_date);
        date.setText(DateFormat.getDateInstance(DateFormat.FULL, Locale.FRENCH).format(new Date()));
        showSection(selector.getCheckedRadioButtonId());
    }

    private void showSection(int id) {
        boolean showDoc = id == R.id.doc_tab;
        doc.setVisibility(showDoc ? View.VISIBLE : View.GONE);
        dose.setVisibility(showDoc ? View.GONE : View.VISIBLE);
        if (showDoc) {
            doc.refresh();
        } else {
            dose.refresh();
        }
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putInt("tab", selector.getCheckedRadioButtonId());
    }
}
