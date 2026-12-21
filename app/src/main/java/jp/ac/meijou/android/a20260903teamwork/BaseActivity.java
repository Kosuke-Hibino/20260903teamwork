package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.res.Configuration;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;

import java.util.Locale;

/**
 * 【ベースActivityクラス】
 * 全てのActivityの親クラス。`attachBaseContext` で各Activity生成時に言語 (en/ja) を強制構成し、
 * テーマ (Light/Dark) も確実に適用する
 */
public abstract class BaseActivity extends AppCompatActivity {

    @Override
    protected void attachBaseContext(Context newBase) {
        String langCode = AppSettings.getSavedLanguageCode(newBase);
        Locale locale = "ja".equalsIgnoreCase(langCode) ? Locale.JAPANESE : Locale.ENGLISH;
        Locale.setDefault(locale);

        Configuration config = new Configuration(newBase.getResources().getConfiguration());
        config.setLocale(locale);
        Context context = newBase.createConfigurationContext(config);
        super.attachBaseContext(context);
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        int themeMode = AppSettings.getSavedThemeMode(this);
        if (themeMode == 1) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_YES);
        } else if (themeMode == 2) {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM);
        } else {
            AppCompatDelegate.setDefaultNightMode(AppCompatDelegate.MODE_NIGHT_NO);
        }
        super.onCreate(savedInstanceState);
    }
}