package tn.docanddose.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public final class AppDatabase extends SQLiteOpenHelper {
    private static AppDatabase instance;

    public static synchronized AppDatabase getInstance(Context context) {
        if (instance == null) {
            instance = new AppDatabase(context.getApplicationContext());
        }
        return instance;
    }

    private AppDatabase(Context context) {
        super(context, "docanddose.db", null, 1);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE medications (" +
                "id INTEGER PRIMARY KEY, name TEXT NOT NULL, dosage TEXT NOT NULL, " +
                "dose_time TEXT NOT NULL, stock INTEGER NOT NULL CHECK(stock >= 0), " +
                "units_per_dose INTEGER NOT NULL CHECK(units_per_dose > 0), " +
                "low_threshold INTEGER NOT NULL CHECK(low_threshold >= 0))");

        db.execSQL("CREATE TABLE dose_logs (" +
                "medication_id INTEGER NOT NULL REFERENCES medications(id) ON DELETE CASCADE, " +
                "dose_date TEXT NOT NULL, confirmed INTEGER NOT NULL CHECK(confirmed IN (0, 1)), " +
                "units_consumed INTEGER NOT NULL CHECK(units_consumed >= 0), " +
                "CHECK((confirmed = 1 AND units_consumed > 0) OR (confirmed = 0 AND units_consumed = 0)), " +
                "PRIMARY KEY(medication_id, dose_date))");

        db.execSQL("CREATE TABLE appointments (" +
                "id INTEGER PRIMARY KEY, doctor_name TEXT NOT NULL, specialty TEXT NOT NULL, " +
                "appointment_date TEXT NOT NULL, appointment_time TEXT NOT NULL, " +
                "location TEXT, notes TEXT)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Introduce a data-preserving migration here when the schema version changes.
        throw new IllegalStateException("Missing database migration from " + oldVersion + " to " + newVersion);
    }
}
