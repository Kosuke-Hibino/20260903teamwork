package jp.ac.meijou.android.a20260903teamwork;

import android.app.Activity;
import android.content.Intent;

public final class GuestGate {
    private GuestGate() {}

    public static void openLogin(Activity activity) {
        if (!activity.isFinishing() && !activity.isDestroyed()) {
            activity.startActivity(new Intent(activity, WelcomeActivity.class));
        }
    }
}
