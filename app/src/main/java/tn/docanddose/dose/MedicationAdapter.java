package tn.docanddose.dose;

import android.content.Intent;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import android.widget.TextView;
import androidx.recyclerview.widget.RecyclerView;
import java.util.List;

final class MedicationAdapter extends RecyclerView.Adapter<MedicationAdapter.Row> {
    private final List<String> rows;
    private final List<Long> medicationIds;

    MedicationAdapter(List<String> rows, List<Long> medicationIds) {
        this.rows = rows;
        this.medicationIds = medicationIds;
    }

    static final class Row extends RecyclerView.ViewHolder {
        final TextView label;
        Row(TextView label) {
            super(label);
            this.label = label;
        }
    }

    @Override
    public Row onCreateViewHolder(ViewGroup parent, int type) {
        return new Row((TextView) LayoutInflater.from(parent.getContext())
                .inflate(android.R.layout.simple_list_item_1, parent, false));
    }

    @Override
    public void onBindViewHolder(Row row, int index) {
        row.label.setSingleLine(false);
        row.label.setText(rows.get(index));
        long medicationId = medicationIds.get(index);
        row.itemView.setOnClickListener(view -> {
            Intent intent = new Intent(view.getContext(), AddMedicationActivity.class);
            intent.putExtra(AddMedicationActivity.EXTRA_MEDICATION_ID, medicationId);
            view.getContext().startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return rows.size();
    }
}
