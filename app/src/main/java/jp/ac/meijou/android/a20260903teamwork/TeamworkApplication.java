package jp.ac.meijou.android.a20260903teamwork;

import android.app.Application;

import com.google.firebase.FirebaseApp;

import jp.ac.meijou.android.a20260903teamwork.util.ThemeManager;

/**
 * 【カスタムApplicationクラス】
 * アプリ起動時に FirebaseApp および保存されたテーマ設定を安全に復元・適用する
 */
public class TeamworkApplication extends Application {
    @Override
    public void onCreate() {
        super.onCreate();
        try {
            FirebaseApp.initializeApp(this);
        } catch (Exception e) {
            e.printStackTrace();
        }

        try {
            ThemeManager.applySavedTheme(this);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}