package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivitySearchResultBinding;

/**
 * 【メイン画面】料理検索・一覧画面
 * リアルタイム検索、国別カードフィルター、調理時間/難易度フィルター、並び替え、料理ガチャに対応
 */
public class SearchResult extends BaseActivity {

    private ActivitySearchResultBinding binding;
    private PostAdapter adapter;
    private final List<Post> displayedPosts = new ArrayList<>();

    // 検索・フィルター条件の内部状態保持変数
    private String selectedCountry = "すべて";
    private String selectedCookingTimeFilter = "指定なし";
    private String selectedDifficultyFilter = "指定なし";
    private String searchQuery = "";
    private boolean isSavedOnlyFilter = false;
    private int selectedSortOption = 0; // 0: 新しい順, 1: 古い順, 2: いいね順, 3: 保存順
    private boolean isProgrammaticSpinnerChange = false; // チップ連動時の無駄な二重発火ガード

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivitySearchResultBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // システムバーのインセット（余白）調整
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // UIイベントおよびリスナーの初期化設定
        setupBottomNavigation();
        setupFilterToggle();
        setupCountrySpinner();
        setupSortSpinner();
        setupTimeAndDifficultyFilterSpinners();
        setupCountryCards();
        setupSavedFilterToggle();
        setupRandomGachaButton();
        setupRecyclerView();
        setupSearchInput();

        // 初回の投稿リスト更新処理
        updatePostList();
    }

    @Override
    protected void onResume() {
        super.onResume();
        // 詳細画面等から戻った際にも最新の状態（いいね・ブックマーク）を自動反映
        updatePostList();
    }

    /**
     * 画面下部ナビゲーションバーの初期化および画面遷移処理
     */
    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_search);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_search) {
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
     * フィルターパネルの折りたたみ / 展開（開閉）切り替え処理
     * リソース文字列を使用し日本語/英語のローカライズに対応
     */
    private void setupFilterToggle() {
        binding.toggleFilterButton.setText(R.string.btn_filter_closed);
        binding.toggleFilterButton.setOnClickListener(v -> {
            if (binding.collapsibleFilterLayout.getVisibility() == View.VISIBLE) {
                // 閉じる処理
                binding.collapsibleFilterLayout.setVisibility(View.GONE);
                binding.toggleFilterButton.setText(R.string.btn_filter_closed);
                binding.toggleFilterButton.setBackgroundColor(0x00000000);
            } else {
                // 開く処理
                binding.collapsibleFilterLayout.setVisibility(View.VISIBLE);
                binding.toggleFilterButton.setText(R.string.btn_filter_opened);
                binding.toggleFilterButton.setBackgroundColor(0xFFFFE0B2);
            }
        });
    }

    /**
     * 🎲 料理ガチャボタン処理（全投稿からランダムで1つ選出）
     */
    private void setupRandomGachaButton() {
        binding.randomGachaButton.setOnClickListener(v -> {
            Post randomPost = FirebaseRepository.getInstance().getRandomPost();
            if (randomPost != null) {
                Toast.makeText(this, "🎲 " + randomPost.getTitle(), Toast.LENGTH_LONG).show();
                Intent intent = new Intent(SearchResult.this, DisplayPost.class);
                intent.putExtra("post", randomPost);
                startActivity(intent);
            } else {
                Toast.makeText(this, "No posts available", Toast.LENGTH_SHORT).show();
            }
        });
    }

    /**
     * 国別クイック選択カード（横スクロールチップ）の設定およびクリック・ハイライト連動制御
     */
    private void setupCountryCards() {
        binding.chipAll.setText("🌐 " + LanguageUtils.formatCountry(this, "すべて"));
        binding.chipJapan.setText(LanguageUtils.formatCountry(this, "日本"));
        binding.chipItaly.setText(LanguageUtils.formatCountry(this, "イタリア"));
        binding.chipMexico.setText(LanguageUtils.formatCountry(this, "メキシコ"));
        binding.chipThailand.setText(LanguageUtils.formatCountry(this, "タイ"));
        binding.chipFrance.setText(LanguageUtils.formatCountry(this, "フランス"));
        binding.chipIndia.setText(LanguageUtils.formatCountry(this, "インド"));

        binding.chipAll.setOnClickListener(v -> selectCountryFilter("すべて"));
        binding.chipJapan.setOnClickListener(v -> selectCountryFilter("日本"));
        binding.chipItaly.setOnClickListener(v -> selectCountryFilter("イタリア"));
        binding.chipMexico.setOnClickListener(v -> selectCountryFilter("メキシコ"));
        binding.chipThailand.setOnClickListener(v -> selectCountryFilter("タイ"));
        binding.chipFrance.setOnClickListener(v -> selectCountryFilter("フランス"));
        binding.chipIndia.setOnClickListener(v -> selectCountryFilter("インド"));

        updateChipHighlight("すべて");
    }

    /**
     * クイックチップ選択時に国選択ドロップダウン (Spinner) も連動同期＆ハイライト更新
     */
    private void selectCountryFilter(String targetCountryKey) {
        this.selectedCountry = targetCountryKey;
        updateChipHighlight(targetCountryKey);

        // Spinner の選択位置も連動更新
        if (binding.countryFilterSpinner.getAdapter() != null) {
            ArrayAdapter<?> adapter = (ArrayAdapter<?>) binding.countryFilterSpinner.getAdapter();
            for (int i = 0; i < adapter.getCount(); i++) {
                Object itemObj = adapter.getItem(i);
                if (itemObj != null && isCountryMatchKey(itemObj.toString(), targetCountryKey)) {
                    isProgrammaticSpinnerChange = true;
                    binding.countryFilterSpinner.setSelection(i);
                    isProgrammaticSpinnerChange = false;
                    break;
                }
            }
        }
        updatePostList();
    }

    private boolean isCountryMatchKey(String itemStr, String key) {
        if (key.contains("すべて") || key.contains("All")) {
            return itemStr.contains("すべて") || itemStr.contains("All");
        }
        return itemStr.contains(key) || LanguageUtils.formatCountry(this, key).contains(itemStr) || itemStr.contains(LanguageUtils.formatCountry(this, key));
    }

    /**
     * 選択中のチップボタンを濃いオレンジ色背景（ハイライト）にし、未選択は枠線のみにして視覚的フィードバックを提供
     */
    private void updateChipHighlight(String selectedKey) {
        MaterialButton[] chips = new MaterialButton[]{
                (MaterialButton) binding.chipAll, (MaterialButton) binding.chipJapan, (MaterialButton) binding.chipItaly,
                (MaterialButton) binding.chipMexico, (MaterialButton) binding.chipThailand, (MaterialButton) binding.chipFrance, (MaterialButton) binding.chipIndia
        };
        String[] keys = new String[]{"すべて", "日本", "イタリア", "メキシコ", "タイ", "フランス", "インド"};

        int primaryColor = Color.parseColor("#FF7043"); // 通常アクセント色（オレンジ）
        int activeBgColor = Color.parseColor("#E64A19"); // 選択時の濃いアグレッシブオレンジ
        int strokeWidthPx = (int) (1.5f * getResources().getDisplayMetrics().density);

        for (int i = 0; i < chips.length; i++) {
            MaterialButton chip = chips[i];
            boolean isSelected = false;

            if (selectedKey != null) {
                if (keys[i].equals("すべて")) {
                    isSelected = selectedKey.contains("すべて") || selectedKey.contains("All");
                } else {
                    String jaName = keys[i];
                    String enName = LanguageUtils.formatCountry(this, jaName);
                    isSelected = selectedKey.contains(jaName) || selectedKey.contains(enName);
                }
            }

            if (isSelected) {
                chip.setBackgroundColor(activeBgColor);
                chip.setTextColor(Color.WHITE);
                chip.setStrokeColor(ColorStateList.valueOf(activeBgColor));
                chip.setStrokeWidth(strokeWidthPx * 2);
            } else {
                chip.setBackgroundColor(Color.TRANSPARENT);
                chip.setTextColor(primaryColor);
                chip.setStrokeColor(ColorStateList.valueOf(primaryColor));
                chip.setStrokeWidth(strokeWidthPx);
            }
        }
    }

    /**
     * ブックマーク保存済み投稿のみを絞り込むトグルボタンの設定
     */
    private void setupSavedFilterToggle() {
        binding.toggleSavedButton.setOnClickListener(v -> {
            isSavedOnlyFilter = !isSavedOnlyFilter;
            if (isSavedOnlyFilter) {
                binding.toggleSavedButton.setText(R.string.btn_saved);
                binding.toggleSavedButton.setBackgroundColor(0xFFFFE0B2);
            } else {
                binding.toggleSavedButton.setText(R.string.btn_save);
                binding.toggleSavedButton.setBackgroundColor(0x00000000);
            }
            updatePostList();
        });
    }

    /**
     * 国選択ドロップダウン（Spinner）の初期化
     */
    private void setupCountrySpinner() {
        ArrayAdapter<CharSequence> spinnerAdapter = ArrayAdapter.createFromResource(
                this, R.array.country_array, android.R.layout.simple_spinner_item);
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.countryFilterSpinner.setAdapter(spinnerAdapter);

        binding.countryFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (isProgrammaticSpinnerChange) return;
                selectedCountry = parent.getItemAtPosition(position).toString();
                updateChipHighlight(selectedCountry);
                updatePostList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * 並び替えドロップダウン（新しい順、古い順、いいね順、保存順）の初期化
     */
    private void setupSortSpinner() {
        ArrayAdapter<CharSequence> sortAdapter = ArrayAdapter.createFromResource(
                this, R.array.sort_array, android.R.layout.simple_spinner_item);
        sortAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.sortSpinner.setAdapter(sortAdapter);

        binding.sortSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedSortOption = position;
                updatePostList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * 調理時間 ＆ 難易度ドロップダウンフィルターの初期化
     */
    private void setupTimeAndDifficultyFilterSpinners() {
        ArrayAdapter<CharSequence> timeAdapter = ArrayAdapter.createFromResource(
                this, R.array.cooking_time_array, android.R.layout.simple_spinner_item);
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.cookingTimeFilterSpinner.setAdapter(timeAdapter);

        binding.cookingTimeFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedCookingTimeFilter = parent.getItemAtPosition(position).toString();
                updatePostList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        ArrayAdapter<CharSequence> diffAdapter = ArrayAdapter.createFromResource(
                this, R.array.difficulty_array, android.R.layout.simple_spinner_item);
        diffAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.difficultyFilterSpinner.setAdapter(diffAdapter);

        binding.difficultyFilterSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                selectedDifficultyFilter = parent.getItemAtPosition(position).toString();
                updatePostList();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });
    }

    /**
     * 投稿リスト表示用 RecyclerView および アダプターの初期化
     */
    private void setupRecyclerView() {
        binding.postsRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PostAdapter(displayedPosts, post -> {
            // アイテムタップ時に投稿詳細画面へ移動
            Intent intent = new Intent(SearchResult.this, DisplayPost.class);
            intent.putExtra("post", post);
            startActivity(intent);
        });
        adapter.setActionListener(this::updatePostList);
        binding.postsRecyclerView.setAdapter(adapter);
    }

    /**
     * テキスト検索入力欄のリアルタイム入力監視処理
     */
    private void setupSearchInput() {
        binding.searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                searchQuery = s.toString();
                updatePostList();
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    /**
     * リポジトリから条件に該当する投稿を取得しリストを再描画する処理
     */
    private void updatePostList() {
        displayedPosts.clear();
        displayedPosts.addAll(FirebaseRepository.getInstance().filterAndSortPosts(
                searchQuery,
                selectedCountry,
                selectedCookingTimeFilter,
                selectedDifficultyFilter,
                isSavedOnlyFilter,
                selectedSortOption
        ));
        if (adapter != null) {
            adapter.notifyDataSetChanged();
        }

        // 該当データがない場合は空メッセージを表示
        if (displayedPosts.isEmpty()) {
            binding.emptySavedText.setVisibility(View.VISIBLE);
        } else {
            binding.emptySavedText.setVisibility(View.GONE);
        }
    }
}