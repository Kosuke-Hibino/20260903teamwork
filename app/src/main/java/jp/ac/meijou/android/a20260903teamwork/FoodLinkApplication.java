package jp.ac.meijou.android.a20260903teamwork;

import android.app.Application;
import androidx.appcompat.app.AppCompatDelegate;

public final class FoodLinkApplication extends Application {
    @Override public void onCreate() {
        super.onCreate();
        // Before the first screen, so that it does not flash in the other theme.
        AppCompatDelegate.setDefaultNightMode(AppTheme.mode(this));
    }
}
