package tn.docanddose.auth;

import android.app.Activity;
import android.database.sqlite.SQLiteException;
import android.os.Bundle;
import android.text.Editable;
import android.util.Patterns;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;

import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import tn.docanddose.R;

public final class AuthActivity extends Activity {
    private static final ExecutorService ACCOUNT_WORKER = Executors.newSingleThreadExecutor();
    private static final int MIN_PASSWORD_LENGTH = 12;
    private static final int MAX_PASSWORD_LENGTH = 128;

    private EditText email;
    private EditText password;
    private EditText confirmation;
    private TextView error;
    private Button submit;
    private Button switchMode;
    private ProgressBar busy;
    private boolean creatingAccount;

    @Override
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (AccountSession.accountId(this) > 0) {
            AccountSession.openHome(this);
            return;
        }

        setContentView(R.layout.auth_screen);
        email = findViewById(R.id.auth_email);
        password = findViewById(R.id.auth_password);
        confirmation = findViewById(R.id.auth_confirmation);
        error = findViewById(R.id.auth_error);
        submit = findViewById(R.id.auth_submit);
        switchMode = findViewById(R.id.auth_switch);
        busy = findViewById(R.id.auth_busy);
        submit.setOnClickListener(v -> submit());
        switchMode.setOnClickListener(v -> showMode(!creatingAccount));
        showMode(state != null && state.getBoolean("creating_account"));
    }

    @Override
    protected void onSaveInstanceState(Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("creating_account", creatingAccount);
    }

    private void showMode(boolean create) {
        creatingAccount = create;
        ((TextView) findViewById(R.id.auth_title)).setText(create ? R.string.auth_create : R.string.auth_sign_in);
        findViewById(R.id.auth_confirmation_group).setVisibility(create ? View.VISIBLE : View.GONE);
        findViewById(R.id.auth_password_hint).setVisibility(create ? View.VISIBLE : View.GONE);
        submit.setText(create ? R.string.auth_create : R.string.auth_sign_in);
        switchMode.setText(create ? R.string.auth_back_to_sign_in : R.string.auth_create);
        password.getText().clear();
        confirmation.getText().clear();
        error.setVisibility(View.GONE);
    }

    private void submit() {
        String normalizedEmail = email.getText().toString().trim().toLowerCase(Locale.ROOT);
        if (normalizedEmail.length() > 254 || !Patterns.EMAIL_ADDRESS.matcher(normalizedEmail).matches()) {
            showError(R.string.auth_invalid_email);
            return;
        }
        boolean create = creatingAccount;
        int length = password.length();
        if (length == 0 || length > MAX_PASSWORD_LENGTH || (create && length < MIN_PASSWORD_LENGTH)) {
            showError(create ? R.string.auth_password_rules : R.string.auth_invalid_credentials);
            return;
        }
        char[] secret = readPassword(password);
        if (create) {
            char[] repeated = readPassword(confirmation);
            boolean matches = Arrays.equals(secret, repeated);
            Arrays.fill(repeated, '\0');
            if (!matches) {
                Arrays.fill(secret, '\0');
                showError(R.string.auth_password_mismatch);
                return;
            }
        }

        InputMethodManager keyboard = getSystemService(InputMethodManager.class);
        keyboard.hideSoftInputFromWindow(submit.getWindowToken(), 0);
        error.setVisibility(View.GONE);
        setBusy(true);
        ACCOUNT_WORKER.execute(() -> {
            long id = 0;
            int failure = create ? R.string.auth_email_exists : R.string.auth_invalid_credentials;
            LocalAccounts accounts = new LocalAccounts(getApplicationContext());
            try {
                id = create ? accounts.create(normalizedEmail, secret) : accounts.authenticate(normalizedEmail, secret);
            } catch (GeneralSecurityException | SQLiteException exception) {
                failure = R.string.auth_storage_error;
            } finally {
                Arrays.fill(secret, '\0');
                accounts.close();
            }
            long result = id;
            int message = failure;
            runOnUiThread(() -> finishRequest(result, normalizedEmail, message));
        });
    }

    private static char[] readPassword(EditText field) {
        Editable text = field.getText();
        char[] chars = new char[text.length()];
        text.getChars(0, text.length(), chars, 0);
        return chars;
    }

    private void finishRequest(long id, String accountEmail, int errorMessage) {
        if (isFinishing() || isDestroyed()) {
            return;
        }
        setBusy(false);
        if (id > 0) {
            password.getText().clear();
            confirmation.getText().clear();
            AccountSession.signIn(this, id, accountEmail);
        } else {
            showError(errorMessage);
        }
    }

    private void setBusy(boolean working) {
        email.setEnabled(!working);
        password.setEnabled(!working);
        confirmation.setEnabled(!working);
        submit.setEnabled(!working);
        switchMode.setEnabled(!working);
        busy.setVisibility(working ? View.VISIBLE : View.GONE);
    }

    private void showError(int message) {
        error.setText(message);
        error.setVisibility(View.VISIBLE);
    }
}
