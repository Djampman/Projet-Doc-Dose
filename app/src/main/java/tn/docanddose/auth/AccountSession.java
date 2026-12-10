package tn.docanddose.auth;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;

import tn.docanddose.MainActivity;

public final class AccountSession {
    private AccountSession() {}

    public static long accountId(Context context) {
        return preferences(context).getLong("account_id", 0);
    }

    public static String email(Context context) {
        return preferences(context).getString("email", "");
    }

    static void signIn(Activity activity, long accountId, String email) {
        preferences(activity).edit().putLong("account_id", accountId).putString("email", email).apply();
        openHome(activity);
    }

    public static void signOut(Activity activity) {
        preferences(activity).edit().clear().apply();
        openLogin(activity);
    }

    public static void openLogin(Activity activity) {
        replaceTask(activity, AuthActivity.class);
    }

    static void openHome(Activity activity) {
        replaceTask(activity, MainActivity.class);
    }

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("account_session", Context.MODE_PRIVATE);
    }

    private static void replaceTask(Activity activity, Class<? extends Activity> destination) {
        Intent intent = new Intent(activity, destination)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
