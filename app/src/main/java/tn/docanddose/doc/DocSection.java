package tn.docanddose.doc;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.util.AttributeSet;
import android.view.View;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.Toast;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import tn.docanddose.R;

public final class DocSection extends FrameLayout {
    private final RecyclerView list;
    private final View empty;
    private final AppointmentAdapter adapter = new AppointmentAdapter();
    private final AppointmentDao dao;
    private final RecyclerView pastList;
    private final Button pastToggle;
    private final AppointmentAdapter pastAdapter = new AppointmentAdapter(false);
    private boolean pastExpanded;

    public DocSection(Context context, AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.doc_section, this);
        dao = new AppointmentDao(context);
        list = findViewById(R.id.doc_list);
        list.setLayoutManager(new LinearLayoutManager(context));
        list.setAdapter(adapter);
        adapter.setOnItemClick(a -> context.startActivity(
                new Intent(context, AddAppointmentActivity.class)
                        .putExtra(AddAppointmentActivity.EXTRA_ID, a.id)));
        empty = findViewById(R.id.doc_empty);
        pastList = findViewById(R.id.doc_past_list);
        pastList.setLayoutManager(new LinearLayoutManager(context));
        pastList.setAdapter(pastAdapter);
        pastAdapter.setOnItemClick(this::showPastDetails);
        pastToggle = findViewById(R.id.doc_past_toggle);
        pastToggle.setOnClickListener(view -> {
            pastExpanded = !pastExpanded;
            updatePastVisibility();
        });
        findViewById(R.id.doc_add).setOnClickListener(view ->
                context.startActivity(new Intent(context, AddAppointmentActivity.class)));
    }

    public void refresh() {
        adapter.setItems(dao.getUpcoming());
        boolean hasItems = adapter.getItemCount() > 0;
        empty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
        pastAdapter.setItems(dao.getPast());
        updatePastVisibility();
    }

    private void updatePastVisibility() {
        boolean hasPast = pastAdapter.getItemCount() > 0;
        pastToggle.setVisibility(hasPast ? View.VISIBLE : View.GONE);
        pastToggle.setText(pastExpanded ? R.string.doc_past_hide : R.string.doc_past_show);
        pastList.setVisibility(hasPast && pastExpanded ? View.VISIBLE : View.GONE);
    }

    private void showPastDetails(AppointmentDao.Appointment appointment) {
        StringBuilder details = new StringBuilder(appointment.specialty)
                .append("\n").append(appointment.date).append("  ").append(appointment.time);
        if (appointment.location != null && !appointment.location.isEmpty()) {
            details.append("\n\n").append(appointment.location);
        }
        if (appointment.notes != null && !appointment.notes.isEmpty()) {
            details.append("\n\n").append(appointment.notes);
        }
        new AlertDialog.Builder(getContext())
                .setTitle(appointment.doctor)
                .setMessage(details)
                .setNegativeButton(android.R.string.ok, null)
                .setNeutralButton(R.string.doc_delete, (dialog, which) -> confirmPastDeletion(appointment.id))
                .show();
    }

    private void confirmPastDeletion(long id) {
        new AlertDialog.Builder(getContext())
                .setTitle(R.string.doc_delete_title)
                .setMessage(R.string.doc_delete_message)
                .setNegativeButton(R.string.doc_cancel, null)
                .setPositiveButton(R.string.doc_delete, (dialog, which) -> {
                    if (dao.delete(id) != 1) {
                        Toast.makeText(getContext(), R.string.doc_error_delete, Toast.LENGTH_SHORT).show();
                    }
                    refresh();
                })
                .show();
    }
}