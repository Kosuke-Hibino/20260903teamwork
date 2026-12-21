
package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;

/**
 * 【エントリーポイント】
 * 設定（テーマ・言語）の復元初期化およびユーザー登録状態に応じた画面振り分け（SearchResult or UserRegistration）を担当
 */
public class MainActivity extends BaseActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        AppSettings.init(this);
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);

        // ユーザー登録状況を確認して画面遷移
        if (FirebaseRepository.getInstance().isUserRegistered()) {
            Intent intent = new Intent(this, SearchResult.class);
            startActivity(intent);
        } else {
            Intent intent = new Intent(this, UserRegistration.class);
            intent.putExtra("isFirstLaunch", true);
            startActivity(intent);
        }
        finish();
    }
}