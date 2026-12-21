package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityDisplayUserBinding;

/**
 * 【ユーザー詳細・プロフ画面】
 * 投稿者の情報（名前、居住国）および設定された複数SNSリンクの閲覧・外部アクセスを担当
 */
public class DisplayUser extends BaseActivity {

    private ActivityDisplayUserBinding binding;
    private User displayedUser;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityDisplayUserBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 余白調整
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 表示対象のユーザー情報をIntentまたはリポジトリから取得
        if (getIntent() != null && getIntent().hasExtra("user")) {
            displayedUser = (User) getIntent().getSerializableExtra("user");
        } else {
            displayedUser = FirebaseRepository.getInstance().getCurrentUser();
        }

        setupBottomNavigation();
        setupViews();
        setupListeners();
    }

    /**
     * 下部ナビゲーションバーの遷移設定
     */
    private void setupBottomNavigation() {
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_search) {
                startActivity(new Intent(this, SearchResult.class));
                return true;
            } else if (itemId == R.id.nav_create) {
                startActivity(new Intent(this, CreatePost.class));
                return true;
            } else if (itemId == R.id.nav_user) {
                startActivity(new Intent(this, UserRegistration.class));
                return true;
            }
            return false;
        });
    }

    /**
     * ユーザープロフおよび登録されている複数SNSアクセスボタンの動的生成・描画
     */
    private void setupViews() {
        if (displayedUser != null) {
            binding.profileUserName.setText(displayedUser.getName());
            binding.profileUserCountry.setText(LanguageUtils.formatCountry(this, displayedUser.getCountry()));

            binding.snsAccountsContainer.removeAllViews();
            if (displayedUser.getSnsAccounts() != null && !displayedUser.getSnsAccounts().isEmpty()) {
                binding.noSnsText.setVisibility(View.GONE);
                for (SnsAccount acc : displayedUser.getSnsAccounts()) {
                    Button btn = new Button(this);
                    btn.setLayoutParams(new LinearLayout.LayoutParams(
                            LinearLayout.LayoutParams.MATCH_PARENT,
                            LinearLayout.LayoutParams.WRAP_CONTENT
                    ));
                    ((LinearLayout.LayoutParams) btn.getLayoutParams()).setMargins(0, 8, 0, 8);
                    btn.setText(acc.getPlatform() + " ↗");
                    btn.setBackgroundColor(0xFF2E7D32);
                    btn.setTextColor(0xFFFFFFFF);
                    btn.setOnClickListener(v -> openUrl(acc.getUrl()));
                    binding.snsAccountsContainer.addView(btn);
                }
            } else {
                binding.noSnsText.setVisibility(View.VISIBLE);
            }
        }
    }

    /**
     * 外部SNSページのURLをブラウザ/アプリで開く暗黙的Intent処理
     */
    private void openUrl(String rawUrl) {
        if (rawUrl != null && !rawUrl.trim().isEmpty()) {
            String url = rawUrl.trim();
            if (!url.startsWith("http://") && !url.startsWith("https://")) {
                url = "https://" + url;
            }
            try {
                Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                startActivity(intent);
            } catch (Exception e) {
                Toast.makeText(this, R.string.toast_sns_failed, Toast.LENGTH_SHORT).show();
            }
        } else {
            Toast.makeText(this, R.string.toast_invalid_url, Toast.LENGTH_SHORT).show();
        }
    }

    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> finish());
    }
}