package tn.docanddose.dose;

import android.content.Context;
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
        // Load this section's SQLite rows into its adapter here when implementing the feature.
        RecyclerView.Adapter<?> adapter = list.getAdapter();
        boolean hasItems = adapter != null && adapter.getItemCount() > 0;
        empty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    }
}
