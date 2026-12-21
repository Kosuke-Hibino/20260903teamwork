package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityUserRegistrationBinding;

/**
 * 【マイページ / ユーザー登録・設定画面】
 * プロフィール画像、ユーザー名（必須）、居住国（必須）、複数SNSリンク登録、アプリ設定（テーマ・言語）、自分の投稿管理（閲覧・編集・削除）を担当
 */
public class UserRegistration extends BaseActivity {

    private ActivityUserRegistrationBinding binding;
    private boolean isFirstLaunch = false; // 初回起動時の未登録状態フラグ
    private String selectedIconUriString = ""; // 選択されたアイコン画像URI
    private final List<View> snsRowViews = new ArrayList<>(); // 動的追加されたSNS入力行ビューリスト

    // ギャラリーからプロフィール画像を選択するための ActivityResultLauncher
    private final ActivityResultLauncher<String> getContentLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedIconUriString = uri.toString();
                    binding.userIconPreview.setImageURI(uri);
                    Toast.makeText(this, R.string.toast_photo_selected, Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityUserRegistrationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 余白調整
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 初回起動での未登録ガード処理
        if (getIntent() != null && getIntent().getBooleanExtra("isFirstLaunch", false)) {
            isFirstLaunch = true;
            binding.welcomeBanner.setVisibility(View.VISIBLE);
        }

        setupBottomNavigation();
        setupCountrySpinner();
        setupAppSettingsSpinners();
        loadCurrentUserData();

        binding.userIconPreview.setOnClickListener(v -> getContentLauncher.launch("image/*"));
        binding.addSnsButton.setOnClickListener(v -> addSnsRow(null, null));
        binding.saveUserButton.setOnClickListener(v -> saveUserData());
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 自分の投稿一覧を最新状態に再読み込み
        loadMyPosts();
    }

    /**
     * 下部ナビゲーションバーの各種遷移制御（未登録時は画面移動をガード）
     */
    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_user);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_search) {
                if (isFirstLaunch && !FirebaseRepository.getInstance().isUserRegistered()) {
                    Toast.makeText(this, R.string.toast_register_first, Toast.LENGTH_SHORT).show();
                    return false;
                }
                startActivity(new Intent(this, SearchResult.class));
                return true;
            } else if (itemId == R.id.nav_create) {
                if (isFirstLaunch && !FirebaseRepository.getInstance().isUserRegistered()) {
                    Toast.makeText(this, R.string.toast_register_first, Toast.LENGTH_SHORT).show();
                    return false;
                }
                startActivity(new Intent(this, CreatePost.class));
                return true;
            } else if (itemId == R.id.nav_user) {
                return true;
            }
            return false;
        });
    }

    /**
     * 国選択ドロップダウン（Spinner）の初期化
     */
    private void setupCountrySpinner() {
        ArrayAdapter<CharSequence> countryAdapter = ArrayAdapter.createFromResource(
                this, R.array.country_array, android.R.layout.simple_spinner_item);
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.countrySpinner.setAdapter(countryAdapter);
    }

    /**
     * アプリ設定（テーマ・表示言語）のドロップダウン初期化および変更リスナー設定
     * 初期表示は 0 (Light Mode) および 0 (English)
     */
    private void setupAppSettingsSpinners() {
        // テーマ（0: ライトモード (Default), 1: ダークモード, 2: システム設定に従う）
        ArrayAdapter<CharSequence> themeAdapter = ArrayAdapter.createFromResource(
                this, R.array.theme_array, android.R.layout.simple_spinner_item);
        themeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.themeSpinner.setAdapter(themeAdapter);

        int savedTheme = AppSettings.getSavedThemeMode(this);
        binding.themeSpinner.setSelection(savedTheme);

        // スピナー初期化完了後にリスナーをアタッチして連続チカチカループを防ぐ
        binding.themeSpinner.post(() -> {
            binding.themeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    if (position != AppSettings.getSavedThemeMode(UserRegistration.this)) {
                        AppSettings.applyAndSaveTheme(UserRegistration.this, position);
                        recreate();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        });

        // 言語（0: "en" 英語 (Default), 1: "ja" 日本語）
        ArrayAdapter<CharSequence> langAdapter = ArrayAdapter.createFromResource(
                this, R.array.language_array, android.R.layout.simple_spinner_item);
        langAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.languageSpinner.setAdapter(langAdapter);

        String savedLang = AppSettings.getSavedLanguageCode(this);
        if ("ja".equalsIgnoreCase(savedLang)) {
            binding.languageSpinner.setSelection(1);
        } else {
            binding.languageSpinner.setSelection(0); // Default: 0 (English)
        }

        binding.languageSpinner.post(() -> {
            binding.languageSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
                @Override
                public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                    String targetLangCode = position == 1 ? "ja" : "en";
                    if (!targetLangCode.equalsIgnoreCase(AppSettings.getSavedLanguageCode(UserRegistration.this))) {
                        AppSettings.applyAndSaveLanguage(UserRegistration.this, targetLangCode);
                        recreate();
                    }
                }

                @Override
                public void onNothingSelected(AdapterView<?> parent) {}
            });
        });
    }

    /**
     * 複数SNSリンク入力行の動的追加処理 (Instagram, X, TikTok, YouTube等)
     */
    private void addSnsRow(String platform, String url) {
        View rowView = LayoutInflater.from(this).inflate(R.layout.item_sns_input, binding.snsListContainer, false);
        Spinner platformSpinner = rowView.findViewById(R.id.sns_platform_spinner);
        EditText urlEditText = rowView.findViewById(R.id.sns_url_edit_text);
        View removeButton = rowView.findViewById(R.id.remove_sns_button);

        ArrayAdapter<CharSequence> snsAdapter = ArrayAdapter.createFromResource(
                this, R.array.sns_array, android.R.layout.simple_spinner_item);
        snsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        platformSpinner.setAdapter(snsAdapter);

        if (platform != null) {
            int pos = snsAdapter.getPosition(platform);
            if (pos >= 0) platformSpinner.setSelection(pos);
        }
        if (url != null) {
            urlEditText.setText(url);
        }

        removeButton.setOnClickListener(v -> {
            binding.snsListContainer.removeView(rowView);
            snsRowViews.remove(rowView);
        });

        binding.snsListContainer.addView(rowView);
        snsRowViews.add(rowView);
    }

    /**
     * 登録済みのユーザー情報を画面フォームに展開・読み込む処理
     */
    @SuppressWarnings("unchecked")
    private void loadCurrentUserData() {
        User currentUser = FirebaseRepository.getInstance().getCurrentUser();
        if (currentUser != null && currentUser.getName() != null && !currentUser.getName().isEmpty()) {
            binding.nameEditText.setText(currentUser.getName());

            if (currentUser.getIconUrl() != null && !currentUser.getIconUrl().isEmpty()) {
                selectedIconUriString = currentUser.getIconUrl();
                try {
                    binding.userIconPreview.setImageURI(Uri.parse(selectedIconUriString));
                } catch (Exception e) {
                    binding.userIconPreview.setImageResource(R.drawable.test_user_image);
                }
            }

            // 国選択
            if (currentUser.getCountry() != null) {
                ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.countrySpinner.getAdapter();
                if (adapter != null) {
                    int pos = adapter.getPosition(currentUser.getCountry());
                    if (pos >= 0) {
                        binding.countrySpinner.setSelection(pos);
                    }
                }
            }

            // 複数SNS入力行の読み込み
            if (currentUser.getSnsAccounts() != null && !currentUser.getSnsAccounts().isEmpty()) {
                for (SnsAccount acc : currentUser.getSnsAccounts()) {
                    addSnsRow(acc.getPlatform(), acc.getUrl());
                }
            }
        }
        loadMyPosts();
    }

    /**
     * 自分が投稿した料理の一覧の表示および閲覧・編集・削除機能の提供
     */
    private void loadMyPosts() {
        binding.myPostsContainer.removeAllViews();
        User currentUser = FirebaseRepository.getInstance().getCurrentUser();
        if (currentUser == null || currentUser.getId() == null) return;

        List<Post> myPosts = FirebaseRepository.getInstance().getPostsByUserId(currentUser.getId());
        if (myPosts.isEmpty()) {
            binding.noMyPostsText.setVisibility(View.VISIBLE);
        } else {
            binding.noMyPostsText.setVisibility(View.GONE);
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd", Locale.JAPAN);

            for (Post p : myPosts) {
                View cardView = LayoutInflater.from(this).inflate(R.layout.item_my_post, binding.myPostsContainer, false);
                View clickArea = cardView.findViewById(R.id.my_post_click_area);
                TextView titleText = cardView.findViewById(R.id.my_post_title);
                TextView countryText = cardView.findViewById(R.id.my_post_country);
                TextView dateText = cardView.findViewById(R.id.my_post_date);
                Button editBtn = cardView.findViewById(R.id.my_post_edit_button);
                Button deleteBtn = cardView.findViewById(R.id.my_post_delete_button);

                titleText.setText(p.getTitle() != null && !p.getTitle().isEmpty() ? p.getTitle() : "無題の投稿");
                countryText.setText(LanguageUtils.formatCountry(this, p.getCountry()));
                if (p.getCreatedAt() > 0) {
                    dateText.setText(sdf.format(new Date(p.getCreatedAt())));
                } else {
                    dateText.setText("");
                }

                // タップで投稿詳細画面を開く
                clickArea.setOnClickListener(v -> {
                    Intent intent = new Intent(this, DisplayPost.class);
                    intent.putExtra("post", p);
                    startActivity(intent);
                });

                // 編集ボタンで編集モード起動
                editBtn.setOnClickListener(v -> {
                    Intent intent = new Intent(this, CreatePost.class);
                    intent.putExtra("editPost", p);
                    startActivity(intent);
                });

                // 削除ボタン
                deleteBtn.setOnClickListener(v -> {
                    FirebaseRepository.getInstance().deletePost(p.getId());
                    Toast.makeText(this, R.string.toast_post_deleted, Toast.LENGTH_SHORT).show();
                    loadMyPosts();
                });

                binding.myPostsContainer.addView(cardView);
            }
        }
    }

    /**
     * ユーザー登録・設定情報の保存処理（必須バリデーション ＆ 過去投稿の自動連動更新含む）
     */
    private void saveUserData() {
        String name = binding.nameEditText.getText().toString().trim();
        String country = binding.countrySpinner.getSelectedItem() != null
                ? binding.countrySpinner.getSelectedItem().toString()
                : "";

        // 必須入力項目の検証
        if (name.isEmpty()) {
            Toast.makeText(this, R.string.toast_enter_name_req, Toast.LENGTH_SHORT).show();
            binding.nameEditText.requestFocus();
            return;
        }

        if (country.isEmpty() || country.equals("すべて") || country.equals("All Countries")) {
            Toast.makeText(this, R.string.toast_select_country_req, Toast.LENGTH_SHORT).show();
            return;
        }

        // 任意：複数SNS情報の収集
        List<SnsAccount> snsAccounts = new ArrayList<>();
        for (View row : snsRowViews) {
            Spinner platformSpinner = row.findViewById(R.id.sns_platform_spinner);
            EditText urlEditText = row.findViewById(R.id.sns_url_edit_text);

            String platform = platformSpinner.getSelectedItem() != null ? platformSpinner.getSelectedItem().toString() : "";
            String url = urlEditText.getText().toString().trim();

            if (!url.isEmpty()) {
                snsAccounts.add(new SnsAccount(platform, url));
            }
        }

        // リポジトリへユーザー保存 ＆ 過去の全投稿の投稿者名・国情報も一括連動更新
        User user = new User("u1", name, country, selectedIconUriString, snsAccounts);
        FirebaseRepository.getInstance().setCurrentUser(user);
        FirebaseRepository.getInstance().updateUserPostsInfo(user);

        Toast.makeText(this, R.string.toast_user_updated, Toast.LENGTH_SHORT).show();

        // 登録完了後、メイン検索画面へ
        Intent intent = new Intent(this, SearchResult.class);
        startActivity(intent);
        finish();
    }
}