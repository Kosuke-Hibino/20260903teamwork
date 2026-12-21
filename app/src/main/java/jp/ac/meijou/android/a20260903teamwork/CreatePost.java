package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.ArrayAdapter;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityCreatePostBinding;

/**
 * 【新規投稿作成 / 編集画面】
 * 料理タイトル、国・地域、調理時間、難易度、複数写真、材料、手順、エピソードの入力・投稿更新を担当
 */
public class CreatePost extends BaseActivity {

    private ActivityCreatePostBinding binding;
    private Post editingPost = null; // 編集モード時に渡される既存の投稿データ
    private final List<String> selectedImageUriStrings = new ArrayList<>(); // 選択された画像URI文字列リスト

    // ギャラリーから複数画像を選択するための ActivityResultLauncher
    private final ActivityResultLauncher<String> getMultipleContentLauncher =
            registerForActivityResult(new ActivityResultContracts.GetMultipleContents(), uris -> {
                if (uris != null && !uris.isEmpty()) {
                    selectedImageUriStrings.clear();
                    for (Uri u : uris) {
                        selectedImageUriStrings.add(u.toString());
                    }
                    updatePhotoCountAndPreview();
                    Toast.makeText(this, uris.size() + " " + getString(R.string.toast_photos_selected), Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCreatePostBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // インセット（余白）調整
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // 編集モードでの起動チェック
        if (getIntent() != null && getIntent().hasExtra("editPost")) {
            editingPost = (Post) getIntent().getSerializableExtra("editPost");
        }

        setupBottomNavigation();
        setupSpinners();
        setupListeners();
        loadEditingPostData();
    }

    /**
     * 下部ナビゲーションバーの各種遷移設定
     */
    private void setupBottomNavigation() {
        binding.bottomNavigation.setSelectedItemId(R.id.nav_create);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();
            if (itemId == R.id.nav_search) {
                startActivity(new Intent(this, SearchResult.class));
                return true;
            } else if (itemId == R.id.nav_create) {
                return true;
            } else if (itemId == R.id.nav_user) {
                startActivity(new Intent(this, UserRegistration.class));
                return true;
            }
            return false;
        });
    }

    /**
     * 各種ドロップダウン（国名、調理時間、難易度）のスピナーアダプター設定
     */
    private void setupSpinners() {
        ArrayAdapter<CharSequence> countryAdapter = ArrayAdapter.createFromResource(
                this, R.array.country_array, android.R.layout.simple_spinner_item);
        countryAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.countryPostSpinner.setAdapter(countryAdapter);

        ArrayAdapter<CharSequence> timeAdapter = ArrayAdapter.createFromResource(
                this, R.array.cooking_time_array, android.R.layout.simple_spinner_item);
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.cookingTimeSpinner.setAdapter(timeAdapter);

        ArrayAdapter<CharSequence> difficultyAdapter = ArrayAdapter.createFromResource(
                this, R.array.difficulty_array, android.R.layout.simple_spinner_item);
        difficultyAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.difficultySpinner.setAdapter(difficultyAdapter);
    }

    /**
     * 編集モードの場合、既存投稿データを各フォームにセットする処理
     */
    @SuppressWarnings("unchecked")
    private void loadEditingPostData() {
        if (editingPost != null) {
            binding.postButton.setText(R.string.btn_update);
            binding.titleEditText.setText(editingPost.getTitle());
            binding.ingredientsEditText.setText(editingPost.getIngredients());
            binding.stepsEditText.setText(editingPost.getSteps());
            binding.episodeEditText.setText(editingPost.getEpisode());

            if (editingPost.getCountry() != null) {
                ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.countryPostSpinner.getAdapter();
                if (adapter != null) {
                    int pos = adapter.getPosition(editingPost.getCountry());
                    if (pos >= 0) binding.countryPostSpinner.setSelection(pos);
                }
            }

            if (editingPost.getCookingTime() != null) {
                ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.cookingTimeSpinner.getAdapter();
                if (adapter != null) {
                    int pos = adapter.getPosition(editingPost.getCookingTime());
                    if (pos >= 0) binding.cookingTimeSpinner.setSelection(pos);
                }
            }

            if (editingPost.getDifficulty() != null) {
                ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.difficultySpinner.getAdapter();
                if (adapter != null) {
                    int pos = adapter.getPosition(editingPost.getDifficulty());
                    if (pos >= 0) binding.difficultySpinner.setSelection(pos);
                }
            }

            if (editingPost.getImageUrls() != null && !editingPost.getImageUrls().isEmpty()) {
                selectedImageUriStrings.clear();
                selectedImageUriStrings.addAll(editingPost.getImageUrls());
            }
        }
        updatePhotoCountAndPreview();
    }

    /**
     * 写真選択枚数のカウントテキスト更新およびスライドプレビュー (ViewPager2) のセットアップ
     */
    private void updatePhotoCountAndPreview() {
        binding.selectedPhotoCountText.setText(getString(R.string.label_photo_opt) + ": " + selectedImageUriStrings.size());
        ImagePagerAdapter pagerAdapter = new ImagePagerAdapter(selectedImageUriStrings);
        binding.postImagePreviewPager.setAdapter(pagerAdapter);
    }

    /**
     * ボタンの各種クリックイベント設定（写真選択、投稿・更新保存処理）
     */
    private void setupListeners() {
        binding.upImageButton.setOnClickListener(v -> getMultipleContentLauncher.launch("image/*"));

        binding.postButton.setOnClickListener(view -> {
            String title = binding.titleEditText.getText().toString().trim();
            // タイトル必須入力チェック
            if (title.isEmpty()) {
                Toast.makeText(this, R.string.toast_enter_title_req, Toast.LENGTH_SHORT).show();
                binding.titleEditText.requestFocus();
                return;
            }

            String country = binding.countryPostSpinner.getSelectedItem() != null
                    ? binding.countryPostSpinner.getSelectedItem().toString()
                    : "その他";

            String timeStr = binding.cookingTimeSpinner.getSelectedItem() != null
                    ? binding.cookingTimeSpinner.getSelectedItem().toString()
                    : "";
            if (timeStr.contains("指定なし") || timeStr.contains("Any")) timeStr = "";

            String diffStr = binding.difficultySpinner.getSelectedItem() != null
                    ? binding.difficultySpinner.getSelectedItem().toString()
                    : "";
            if (diffStr.contains("指定なし") || diffStr.contains("Any")) diffStr = "";

            String ingredients = binding.ingredientsEditText.getText().toString().trim();
            String steps = binding.stepsEditText.getText().toString().trim();
            String episode = binding.episodeEditText.getText().toString().trim();

            User user = FirebaseRepository.getInstance().getCurrentUser();

            if (editingPost != null) {
                // 【既存投稿の更新モード】
                editingPost.setTitle(title);
                editingPost.setCountry(country);
                editingPost.setCookingTime(timeStr);
                editingPost.setDifficulty(diffStr);
                editingPost.setImageUrls(new ArrayList<>(selectedImageUriStrings));
                editingPost.setIngredients(ingredients);
                editingPost.setSteps(steps);
                editingPost.setEpisode(episode);

                FirebaseRepository.getInstance().updatePost(editingPost);
                Toast.makeText(this, R.string.toast_post_updated, Toast.LENGTH_SHORT).show();
            } else {
                // 【新規投稿の作成モード】
                Post newPost = new Post(
                        "p_" + System.currentTimeMillis(),
                        user.getId(),
                        user.getName() != null && !user.getName().isEmpty() ? user.getName() : "Anonymous",
                        user.getCountry() != null ? user.getCountry() : "その他",
                        user.getSnsAccounts(),
                        title,
                        new ArrayList<>(selectedImageUriStrings),
                        ingredients,
                        steps,
                        episode,
                        country,
                        System.currentTimeMillis()
                );
                newPost.setCookingTime(timeStr);
                newPost.setDifficulty(diffStr);

                FirebaseRepository.getInstance().addPost(newPost);
                Toast.makeText(this, R.string.toast_post_created, Toast.LENGTH_SHORT).show();
            }

            // 完了後はメイン検索画面へ移動
            Intent intent = new Intent(this, SearchResult.class);
            startActivity(intent);
            finish();
        });
    }
}