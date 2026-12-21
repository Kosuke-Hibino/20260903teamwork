package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;
import android.content.res.Resources;

import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;

import java.util.Locale;

/**
 * 【アプリ設定管理ヘルパークラス】
 * 初期状態を確実に English (en) かつ Light mode (0) に固定し、SharedPreferences へ保存・適用
 */
public class AppSettings {

    private static final String PREF_NAME = "app_settings_pref";
    private static final String KEY_THEME = "key_theme_mode"; // 0: ライトモード (Default), 1: ダークモード, 2: システム設定に従う
    private static final String KEY_LANGUAGE = "key_language_code"; // "en" (Default English) or "ja"

    /**
     * アプリ起動時にテーマと言語設定を読み込み適用する（未保存の初期状態は強制的に English, Light mode に設定）
     */
    public static void init(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        
        // 未保存の初期状態の場合、明確に SharedPreferences へ 0 (Light) と "en" (English) を書き込む
        if (!pref.contains(KEY_THEME)) {
            pref.edit().putInt(KEY_THEME, 0).apply();
        }
        if (!pref.contains(KEY_LANGUAGE)) {
            pref.edit().putString(KEY_LANGUAGE, "en").apply();
        }

        // テーマ適用 (0 = ライトモード)
        int themeMode = pref.getInt(KEY_THEME, 0);
        applyTheme(themeMode);

        // 言語適用 ("en" = 英語)
        String langCode = pref.getString(KEY_LANGUAGE, "en");
        applyLanguage(context, langCode);
    }

    /**
     * アプリテーマ（ライト/ダーク/システム）の適用と保存
     */
    public static void applyAndSaveTheme(Context context, int themeMode) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().putInt(KEY_THEME, themeMode).apply();
        applyTheme(themeMode);
    }

    private static void applyTheme(int themeMode) {
        if (themeMode == 1) { // ダークモード
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (themeMode == 2) { // システム設定に従う
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else { // ライトモード (Default)
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
    }

    /**
     * 表示言語（日本語/英語）の適用と保存
     */
    public static void applyAndSaveLanguage(Context context, String langCode) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().putString(KEY_LANGUAGE, langCode).apply();
        applyLanguage(context, langCode);
    }

    private static void applyLanguage(Context context, String langCode) {
        Locale locale = "ja".equalsIgnoreCase(langCode) ? Locale.JAPANESE : Locale.ENGLISH;
        Locale.setDefault(locale);

        Resources res = context.getResources();
        Configuration config = new Configuration(res.getConfiguration());
        config.setLocale(locale);
        context.createConfigurationContext(config);

        LocaleListCompat appLocales = LocaleListCompat.forLanguageTags(langCode);
        AppCompatDelegate.setApplicationLocales(appLocales);
    }

    public static int getSavedThemeMode(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return pref.getInt(KEY_THEME, 0); // Default: 0 (Light Mode)
    }

    public static String getSavedLanguageCode(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        return pref.getString(KEY_LANGUAGE, "en"); // Default: "en" (English)
    }

    /**
     * 設定を明示的に初期状態 (English, Light mode) へリセットするヘルパー関数
     */
    public static void resetToDefaults(Context context) {
        SharedPreferences pref = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
        pref.edit().putInt(KEY_THEME, 0).putString(KEY_LANGUAGE, "en").apply();
        applyTheme(0);
        applyLanguage(context, "en");
    }
}