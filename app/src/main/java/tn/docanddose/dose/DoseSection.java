package tn.docanddose.dose;

import android.content.Context;
import android.database.Cursor;
import java.util.ArrayList;
import tn.docanddose.data.AppDatabase;
import android.content.Intent;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import tn.docanddose.R;

public final class DoseSection extends FrameLayout {
    private final RecyclerView list;
    private final View empty;

    public DoseSection(Context context, AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.dose_section, this);
        list = findViewById(R.id.dose_list);
        list.setLayoutManager(new LinearLayoutManager(context));
        empty = findViewById(R.id.dose_empty);
        findViewById(R.id.dose_add).setOnClickListener(view ->
                context.startActivity(new Intent(context, AddMedicationActivity.class)));
    }

    public void refresh() {
        ArrayList<String> rows = new ArrayList<>();
        ArrayList<Long> medicationIds = new ArrayList<>();
        String query = "SELECT name, dosage, dose_time, stock, id FROM medications ORDER BY dose_time, id";
        try (Cursor cursor = AppDatabase.getInstance(getContext()).getReadableDatabase().rawQuery(query, null)) {
            while (cursor.moveToNext()) {
                medicationIds.add(cursor.getLong(4));
                rows.add(cursor.getString(2) + " · " + cursor.getString(0) + " · " + cursor.getString(1)
                        + "\nStock : " + cursor.getInt(3));
            }
        }
        list.setAdapter(new MedicationAdapter(rows, medicationIds));
        boolean hasItems = !rows.isEmpty();
        empty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    }
}

