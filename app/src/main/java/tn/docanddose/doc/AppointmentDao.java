package tn.docanddose.doc;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;
import java.util.Locale;

import tn.docanddose.data.AppDatabase;

public final class AppointmentDao {
    public static final class Appointment {
        public final long id;
        public final String doctor, specialty, date, time, location, notes;

        Appointment(long id, String doctor, String specialty, String date,
                    String time, String location, String notes) {
            this.id = id;
            this.doctor = doctor;
            this.specialty = specialty;
            this.date = date;
            this.time = time;
            this.location = location;
            this.notes = notes;
        }
    }

    private static final String UPCOMING_SQL =
            "SELECT * FROM appointments " +
                    "WHERE appointment_date > ? " +
                    "OR (appointment_date = ? AND appointment_time >= ?) " +
                    "ORDER BY appointment_date, appointment_time, id";

    private final AppDatabase helper;

    public AppointmentDao(Context context) {
        helper = AppDatabase.getInstance(context);
    }

    public static String isoDate(int year, int month0, int day) {
        return String.format(Locale.ROOT, "%04d-%02d-%02d", year, month0 + 1, day);
    }

    public static String isoTime(int hour, int minute) {
        return String.format(Locale.ROOT, "%02d:%02d", hour, minute);
    }

    public static String todayIso() {
        Calendar c = Calendar.getInstance();
        return isoDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH));
    }

    public static String nowIso() {
        Calendar c = Calendar.getInstance();
        return isoTime(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE));
    }

    public long insert(String doctor, String specialty, String date, String time,
                       String location, String notes) {
        ContentValues v = new ContentValues();
        v.put("doctor_name", doctor);
        v.put("specialty", specialty);
        v.put("appointment_date", date);
        v.put("appointment_time", time);
        v.put("location", location.isEmpty() ? null : location);
        v.put("notes", notes.isEmpty() ? null : notes);
        SQLiteDatabase db = helper.getWritableDatabase();
        return db.insert("appointments", null, v);
    }

    public List<Appointment> getUpcoming() {
        String today = todayIso();
        List<Appointment> out = new ArrayList<>();
        SQLiteDatabase db = helper.getReadableDatabase();
        try (Cursor c = db.rawQuery(UPCOMING_SQL, new String[]{today, today, nowIso()})) {
            while (c.moveToNext()) {
                out.add(new Appointment(
                        c.getLong(c.getColumnIndexOrThrow("id")),
                        c.getString(c.getColumnIndexOrThrow("doctor_name")),
                        c.getString(c.getColumnIndexOrThrow("specialty")),
                        c.getString(c.getColumnIndexOrThrow("appointment_date")),
                        c.getString(c.getColumnIndexOrThrow("appointment_time")),
                        c.getString(c.getColumnIndexOrThrow("location")),
                        c.getString(c.getColumnIndexOrThrow("notes"))));
            }
        }
        return out;
    }
    private static ContentValues values(String doctor, String specialty, String date,
                                        String time, String location, String notes) {
        ContentValues v = new ContentValues();
        v.put("doctor_name", doctor);
        v.put("specialty", specialty);
        v.put("appointment_date", date);
        v.put("appointment_time", time);
        v.put("location", location.isEmpty() ? null : location);
        v.put("notes", notes.isEmpty() ? null : notes);
        return v;
    }

    public long insert(String doctor, String specialty, String date, String time,
                       String location, String notes) {
        return helper.getWritableDatabase().insert("appointments", null,
                values(doctor, specialty, date, time, location, notes));
    }

    public int update(long id, String doctor, String specialty, String date, String time,
                      String location, String notes) {
        return helper.getWritableDatabase().update("appointments",
                values(doctor, specialty, date, time, location, notes),
                "id = ?", new String[]{String.valueOf(id)});
    }

    public int delete(long id) {
        return helper.getWritableDatabase().delete("appointments",
                "id = ?", new String[]{String.valueOf(id)});
    }

    public Appointment getById(long id) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM appointments WHERE id = ?", new String[]{String.valueOf(id)})) {
            if (!c.moveToFirst()) return null;
            return new Appointment(
                    c.getLong(c.getColumnIndexOrThrow("id")),
                    c.getString(c.getColumnIndexOrThrow("doctor_name")),
                    c.getString(c.getColumnIndexOrThrow("specialty")),
                    c.getString(c.getColumnIndexOrThrow("appointment_date")),
                    c.getString(c.getColumnIndexOrThrow("appointment_time")),
                    c.getString(c.getColumnIndexOrThrow("location")),
                    c.getString(c.getColumnIndexOrThrow("notes")));
        }
    }
}