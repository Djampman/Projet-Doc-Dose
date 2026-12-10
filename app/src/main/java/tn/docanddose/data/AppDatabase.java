package tn.docanddose.data;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import tn.docanddose.auth.AccountSession;

public final class AppDatabase extends SQLiteOpenHelper {
    private static AppDatabase instance;
    private final long accountId;

    public static synchronized AppDatabase getInstance(Context context) {
        long accountId = AccountSession.accountId(context);
        if (accountId <= 0) {
            throw new IllegalStateException("A local account is required to open health records");
        }
        if (instance == null || instance.accountId != accountId) {
            if (instance != null) {
                instance.close();
            }
            instance = new AppDatabase(context.getApplicationContext(), accountId);
        }
        return instance;
    }

    private AppDatabase(Context context, long accountId) {
        // Keep records from before accounts were added under the first local account.
        super(context, accountId == 1 ? "docanddose.db" : "docanddose_" + accountId + ".db", null, 1);
        this.accountId = accountId;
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
