package tn.docanddose.doc;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;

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

    private static Appointment read(Cursor c) {
        return new Appointment(
                c.getLong(c.getColumnIndexOrThrow("id")),
                c.getString(c.getColumnIndexOrThrow("doctor_name")),
                c.getString(c.getColumnIndexOrThrow("specialty")),
                c.getString(c.getColumnIndexOrThrow("appointment_date")),
                c.getString(c.getColumnIndexOrThrow("appointment_time")),
                c.getString(c.getColumnIndexOrThrow("location")),
                c.getString(c.getColumnIndexOrThrow("notes")));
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

    public List<Appointment> getUpcoming() {
        List<Appointment> out = new ArrayList<>();
        try (Cursor c = queryByCurrentTime(UPCOMING_SQL)) {
            while (c.moveToNext()) out.add(read(c));
        }
        return out;
    }

    public List<Appointment> getPast() {
        List<Appointment> past = new ArrayList<>();
        try (Cursor c = queryByCurrentTime("SELECT * FROM appointments "
                + "WHERE appointment_date < ? "
                + "OR (appointment_date = ? AND appointment_time < ?) "
                + "ORDER BY appointment_date DESC, appointment_time DESC, id DESC")) {
            while (c.moveToNext()) past.add(read(c));
        }
        return past;
    }

    public Appointment getNextUpcoming() {
        try (Cursor c = queryByCurrentTime(UPCOMING_SQL + " LIMIT 1")) {
            return c.moveToFirst() ? read(c) : null;
        }
    }

    private Cursor queryByCurrentTime(String query) {
        Calendar now = Calendar.getInstance();
        String today = isoDate(now.get(Calendar.YEAR), now.get(Calendar.MONTH), now.get(Calendar.DAY_OF_MONTH));
        String time = isoTime(now.get(Calendar.HOUR_OF_DAY), now.get(Calendar.MINUTE));
        return helper.getReadableDatabase().rawQuery(query, new String[]{today, today, time});
    }

    public Appointment getById(long id) {
        try (Cursor c = helper.getReadableDatabase().rawQuery(
                "SELECT * FROM appointments WHERE id = ?", new String[]{String.valueOf(id)})) {
            return c.moveToFirst() ? read(c) : null;
        }
    }
}
