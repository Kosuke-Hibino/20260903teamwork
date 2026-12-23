package jp.ac.meijou.android.a20260903teamwork.util;

import android.content.Context;
import android.content.SharedPreferences;
import androidx.appcompat.app.AppCompatDelegate;

/**
 * 【テーマ管理クラス】
 * 端末内の SharedPreferences のみにライト/ダーク/システムの3モードを保存し、
 * AppCompatDelegate.setDefaultNightMode(...) でアプリ全体のテーマを制御する
 */
public final class ThemeManager {
    private static final String PREF_NAME = "foodlink_theme_prefs";
    private static final String KEY_THEME_MODE = "theme_mode";

    // 0: ライトモード, 1: ダークモード, 2: システム設定に従う（デフォルト）
    public static int getSavedTheme(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return prefs.getInt(KEY_THEME_MODE, 2); // Default: 2 (Follow System)
    }

    public static void saveAndApplyTheme(Context context, int mode) {
        SharedPreferences prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_THEME_MODE, mode).apply();
        applyTheme(mode);
    }

    public static void applySavedTheme(Context context) {
        int mode = getSavedTheme(context);
        applyTheme(mode);
    }

    private static void applyTheme(int mode) {
        switch (mode) {
            case 0:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
                break;
            case 1:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
                break;
            case 2:
            default:
                AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
                break;
        }
    }
}