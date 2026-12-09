package tn.docanddose.doc;

import android.content.Context;
import android.content.Intent;
import android.util.AttributeSet;
import android.view.View;
import android.widget.FrameLayout;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import tn.docanddose.R;

public final class DocSection extends FrameLayout {
    private final RecyclerView list;
    private final View empty;
    private final AppointmentAdapter adapter = new AppointmentAdapter();
    private final AppointmentDao dao;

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
        findViewById(R.id.doc_add).setOnClickListener(view ->
                context.startActivity(new Intent(context, AddAppointmentActivity.class)));
    }

    public void refresh() {
        adapter.setItems(dao.getUpcoming());
        boolean hasItems = adapter.getItemCount() > 0;
        empty.setVisibility(hasItems ? View.GONE : View.VISIBLE);
        list.setVisibility(hasItems ? View.VISIBLE : View.GONE);
    }
}