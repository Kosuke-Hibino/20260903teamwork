package jp.ac.meijou.android.a20260903teamwork;

import android.app.Application;

/**
 * 【カスタムApplicationクラス】
 * プロセス起動時に最優先でアプリ設定（デフォルト：English, Light mode）を初期化・適用する
 */
public class TeamworkApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        // 全Activityの生成前に最優先で初期言語(en)とテーマ(Light)を適用
        AppSettings.init(this);
    }
}