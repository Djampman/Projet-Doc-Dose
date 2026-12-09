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
        final String label;
        final boolean confirmed;
        final String stockWarning;

        Entry(long id, String label, boolean confirmed, String stockWarning) {
            this.id = id;
            this.label = label;
            this.confirmed = confirmed;
            this.stockWarning = stockWarning;
        }
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView label;
        final Button confirmButton;
        final TextView stockWarning;

        Row(View view) {
            super(view);
            label = view.findViewById(R.id.dose_row_label);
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
        row.label.setText(entry.label);
        row.stockWarning.setText(entry.stockWarning);
        row.stockWarning.setVisibility(entry.stockWarning.isEmpty() ? View.GONE : View.VISIBLE);
        row.confirmButton.setText(entry.confirmed ? R.string.dose_undo : R.string.dose_confirm);
        LongConsumer action = entry.confirmed ? undo : confirm;
        row.confirmButton.setOnClickListener(view -> action.accept(entry.id));
        row.label.setOnClickListener(view -> {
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
