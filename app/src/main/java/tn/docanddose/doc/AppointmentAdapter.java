package tn.docanddose.doc;

import android.view.LayoutInflater;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;
import java.util.Date;
import java.util.Locale;
import java.util.TimeZone;
import java.util.concurrent.TimeUnit;
import java.text.ParseException;
import java.text.SimpleDateFormat;

import tn.docanddose.R;

public final class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.Holder> {
    private final List<AppointmentDao.Appointment> items = new ArrayList<>();

    private final boolean showUpcomingTiming;

    public AppointmentAdapter() {
        this(true);
    }

    AppointmentAdapter(boolean showUpcomingTiming) {
        this.showUpcomingTiming = showUpcomingTiming;
    }

    public void setItems(List<AppointmentDao.Appointment> newItems) {
        items.clear();
        items.addAll(newItems);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public Holder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.doc_item, parent, false);
        return new Holder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull Holder h, int position) {
        AppointmentDao.Appointment a = items.get(position);
        h.title.setText(a.doctor);
        h.specialty.setText(a.specialty);
        h.when.setText(a.date + "  " + a.time);
        String timing = showUpcomingTiming ? relativeTiming(h.itemView.getContext(), a.date) : "";
        h.timing.setText(timing);
        h.timing.setVisibility(timing.isEmpty() ? View.GONE : View.VISIBLE);
        boolean hasLocation = a.location != null && !a.location.isEmpty();
        h.location.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
        h.location.setText(hasLocation ? a.location : "");
        h.itemView.setOnClickListener(v -> { if (onItemClick != null) onItemClick.onClick(a); });
    }

    private static String relativeTiming(Context context, String appointmentDate) {
        SimpleDateFormat format = new SimpleDateFormat("yyyy-MM-dd", Locale.ROOT);
        // Compare calendar dates at UTC midnight so clock changes cannot skew the day count.
        format.setTimeZone(TimeZone.getTimeZone("UTC"));
        try {
            Date today = format.parse(AppointmentDao.todayIso());
            Date visit = format.parse(appointmentDate);
            if (today == null || visit == null) {
                return "";
            }
            long days = TimeUnit.MILLISECONDS.toDays(visit.getTime() - today.getTime());
            if (days == 0) {
                return context.getString(R.string.doc_timing_today);
            }
            if (days == 1) {
                return context.getString(R.string.doc_timing_tomorrow);
            }
            return days > 1 ? context.getString(R.string.doc_timing_in_days, days) : "";
        } catch (ParseException ignored) {
            return "";
        }
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title, specialty, when, timing, location;

        Holder(View v) {
            super(v);
            title = v.findViewById(R.id.doc_item_title);
            specialty = v.findViewById(R.id.doc_item_specialty);
            when = v.findViewById(R.id.doc_item_when);
            timing = v.findViewById(R.id.doc_item_timing);
            location = v.findViewById(R.id.doc_item_location);
        }
    }
    public interface OnItemClick { void onClick(AppointmentDao.Appointment a); }
    private OnItemClick onItemClick;

    public void setOnItemClick(OnItemClick l) { onItemClick = l; }
}
