package tn.docanddose.dose;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;
import java.util.function.LongConsumer;
import tn.docanddose.R;

final class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.Row> {
    private final List<Entry> rows;
    private final LongConsumer confirm;
    private final LongConsumer undo;

    MedicationAdapter(List<Entry> rows, LongConsumer confirm, LongConsumer undo) {
        this.rows = rows;
        this.confirm = confirm;
        this.undo = undo;
    }

    static final class Entry {
        final long id;
        final String name;
        final String time;
        final String summary;
        final boolean confirmed;
        final String stockWarning;

        Entry(long id, String name, String time, String summary, boolean confirmed, String stockWarning) {
            this.id = id;
            this.name = name;
            this.time = time;
            this.summary = summary;
            this.confirmed = confirmed;
            this.stockWarning = stockWarning;
        }
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView label;
        final TextView time;
        final TextView status;
        final TextView summary;
        final View details;
        final Button confirmButton;
        final TextView stockWarning;

        Row(View view) {
            super(view);
            label = view.findViewById(R.id.dose_row_label);
            time = view.findViewById(R.id.dose_row_time);
            status = view.findViewById(R.id.dose_row_status);
            summary = view.findViewById(R.id.dose_row_summary);
            details = view.findViewById(R.id.dose_row_details);
            confirmButton = view.findViewById(R.id.dose_row_confirm);
            stockWarning = view.findViewById(R.id.dose_row_stock_warning);
        }
    }

    @Override
    public Row onCreateViewHolder(ViewGroup parent, int type) {
        return new Row(LayoutInflater.from(parent.getContext())
                .inflate(R.layout.dose_row, parent, false));
    }

    @Override
    public void onBindViewHolder(Row row, int index) {
        Entry entry = rows.get(index);
        row.label.setText(entry.name);
        row.time.setText(entry.time);
        row.status.setText(entry.confirmed ? R.string.dose_status_confirmed : R.string.dose_status_pending);
        row.status.setBackgroundResource(entry.confirmed ? R.drawable.ui_mint : R.drawable.ui_track);
        row.summary.setText(entry.summary);
        row.stockWarning.setText(entry.stockWarning);
        row.stockWarning.setVisibility(entry.stockWarning.isEmpty() ? View.GONE : View.VISIBLE);
        row.confirmButton.setText(entry.confirmed ? R.string.dose_undo : R.string.dose_confirm);
        LongConsumer action = entry.confirmed ? undo : confirm;
        row.confirmButton.setOnClickListener(view -> action.accept(entry.id));
        row.details.setOnClickListener(view -> {
            Intent intent = new Intent(view.getContext(), AddMedicationActivity.class);
            intent.putExtra(AddMedicationActivity.EXTRA_MEDICATION_ID, entry.id);
            view.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }
}
