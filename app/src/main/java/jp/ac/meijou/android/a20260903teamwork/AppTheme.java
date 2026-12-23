package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import androidx.appcompat.app.AppCompatDelegate;

/** Light, dark or the device setting. Light until the user chooses. */
final class AppTheme {
    private static final String KEY = "theme";
    static final int[] MODES = {AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM,
            AppCompatDelegate.MODE_NIGHT_NO, AppCompatDelegate.MODE_NIGHT_YES};

    private AppTheme() { }

    static int mode(Context context) {
        return context.getSharedPreferences("display", Context.MODE_PRIVATE)
                .getInt(KEY, AppCompatDelegate.MODE_NIGHT_NO);
    }

    /** Position in MODES. */
    static int selected(Context context) {
        int mode = mode(context);
        for (int i = 0; i < MODES.length; i++) if (MODES[i] == mode) return i;
        return 1;
    }

    static void select(Context context, int mode) {
        context.getSharedPreferences("display", Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply();
        AppCompatDelegate.setDefaultNightMode(mode);
    }
}
