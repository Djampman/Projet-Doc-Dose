package tn.docanddose.doc;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

import tn.docanddose.R;

public final class AppointmentAdapter extends RecyclerView.Adapter<AppointmentAdapter.Holder> {
    private final List<AppointmentDao.Appointment> items = new ArrayList<>();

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
        boolean hasLocation = a.location != null && !a.location.isEmpty();
        h.location.setVisibility(hasLocation ? View.VISIBLE : View.GONE);
        h.location.setText(hasLocation ? a.location : "");
        h.itemView.setOnClickListener(v -> { if (onItemClick != null) onItemClick.onClick(a); });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final TextView title, specialty, when, location;

        Holder(View v) {
            super(v);
            title = v.findViewById(R.id.doc_item_title);
            specialty = v.findViewById(R.id.doc_item_specialty);
            when = v.findViewById(R.id.doc_item_when);
            location = v.findViewById(R.id.doc_item_location);
        }
    }
    public interface OnItemClick { void onClick(AppointmentDao.Appointment a); }
    private OnItemClick onItemClick;

    public void setOnItemClick(OnItemClick l) { onItemClick = l; }
}
