package tn.docanddose.auth;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteConstraintException;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;
import android.os.Build;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class LocalAccounts extends SQLiteOpenHelper {
    private static final String SHA256 = "PBKDF2WithHmacSHA256";
    private static final String SHA1 = "PBKDF2WithHmacSHA1";

    LocalAccounts(Context context) {
        super(context, "docanddose_accounts.db", null, 1);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL("CREATE TABLE accounts (id INTEGER PRIMARY KEY AUTOINCREMENT, "
                + "email TEXT NOT NULL UNIQUE, salt BLOB NOT NULL, password_hash BLOB NOT NULL, "
                + "algorithm TEXT NOT NULL, iterations INTEGER NOT NULL)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        throw new IllegalStateException("Missing accounts migration from " + oldVersion + " to " + newVersion);
    }

    long create(String email, char[] password) throws GeneralSecurityException {
        boolean supportsSha256 = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O;
        String algorithm = supportsSha256 ? SHA256 : SHA1;
        // PBKDF2-HMAC-SHA256 is available from API 26; older Android versions use HMAC-SHA1.
        int iterations = supportsSha256 ? 600_000 : 1_300_000;
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        byte[] hash = derive(password, salt, algorithm, iterations);
        try {
            ContentValues account = new ContentValues();
            account.put("email", email);
            account.put("salt", salt);
            account.put("password_hash", hash);
            account.put("algorithm", algorithm);
            account.put("iterations", iterations);
            return getWritableDatabase().insertOrThrow("accounts", null, account);
        } catch (SQLiteConstraintException duplicateEmail) {
            return 0;
        } finally {
            Arrays.fill(hash, (byte) 0);
        }
    }

    long authenticate(String email, char[] password) throws GeneralSecurityException {
        String[] columns = {"id", "salt", "password_hash", "algorithm", "iterations"};
        long id;
        byte[] salt;
        byte[] expected;
        String algorithm;
        int iterations;
        try (Cursor row = getReadableDatabase().query(
                "accounts", columns, "email = ?", new String[]{email}, null, null, null)) {
            if (!row.moveToFirst()) {
                return 0;
            }
            id = row.getLong(0);
            salt = row.getBlob(1);
            expected = row.getBlob(2);
            algorithm = row.getString(3);
            iterations = row.getInt(4);
        }
        byte[] actual = derive(password, salt, algorithm, iterations);
        try {
            return MessageDigest.isEqual(expected, actual) ? id : 0;
        } finally {
            Arrays.fill(actual, (byte) 0);
            Arrays.fill(expected, (byte) 0);
        }
    }

    private static byte[] derive(char[] password, byte[] salt, String algorithm, int iterations)
            throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, 256);
        try {
            return SecretKeyFactory.getInstance(algorithm).generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
