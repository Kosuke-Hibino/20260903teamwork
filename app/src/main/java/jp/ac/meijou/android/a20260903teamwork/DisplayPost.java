package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityDisplayPostBinding;

/**
 * 【投稿詳細画面】
 * 料理の写真（スライド閲覧）、材料、手順、エピソード、いいね、ブックマーク保存、コメント一覧、Google翻訳、SNSシェアを表示・操作
 */
public class DisplayPost extends BaseActivity {

    private ActivityDisplayPostBinding binding;
    private Post currentPost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityDisplayPostBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        // 余白調整
        ViewCompat.setOnApplyWindowInsetsListener(binding.main, (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        // Intentから表示対象の投稿データを取得
        if (getIntent() != null && getIntent().hasExtra("post")) {
            currentPost = (Post) getIntent().getSerializableExtra("post");
        }

        setupBottomNavigation();
        setupViews();
        setupListeners();
    }

    /**
     * ナビゲーションバーの切り替え処理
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
     * 投稿情報の描画処理（タイトル、投稿日時、タグ、スライド写真、材料、手順、エピソード、コメント）
     */
    private void setupViews() {
        if (currentPost != null) {
            String title = currentPost.getTitle() != null && !currentPost.getTitle().isEmpty()
                    ? currentPost.getTitle()
                    : "無題の料理投稿";
            binding.titleText.setText(title);

            binding.userName.setText(currentPost.getUserName());
            binding.userCountryTag.setText(LanguageUtils.formatCountry(this, currentPost.getUserCountry()));

            // 自分の投稿である場合は「編集」ボタンを表示
            User currentUser = FirebaseRepository.getInstance().getCurrentUser();
            if (currentUser != null && currentUser.getId() != null && currentUser.getId().equals(currentPost.getUserId())) {
                binding.detailEditButton.setVisibility(View.VISIBLE);
            } else {
                binding.detailEditButton.setVisibility(View.GONE);
            }

            // 投稿日時のフォーマット表示
            if (currentPost.getCreatedAt() > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN);
                binding.postDateText.setText(sdf.format(new Date(currentPost.getCreatedAt())));
            } else {
                binding.postDateText.setText("");
            }

            // 調理時間 ＆ 難易度タグの表示設定（言語別動的フォーマット）
            String timeStr = LanguageUtils.formatCookingTime(this, currentPost.getCookingTime());
            String diffStr = LanguageUtils.formatDifficulty(this, currentPost.getDifficulty());

            StringBuilder tags = new StringBuilder();
            if (!timeStr.isEmpty()) {
                tags.append(timeStr);
            }
            if (!diffStr.isEmpty()) {
                if (tags.length() > 0) tags.append(" | ");
                tags.append(diffStr);
            }

            if (tags.length() > 0) {
                binding.postCookingTags.setVisibility(View.VISIBLE);
                binding.postCookingTags.setText(tags.toString());
            } else {
                binding.postCookingTags.setVisibility(View.GONE);
            }

            // 左右スライド写真 (ViewPager2) のセットアップ
            ImagePagerAdapter pagerAdapter = new ImagePagerAdapter(currentPost.getImageUrls());
            binding.postImageViewPager.setAdapter(pagerAdapter);

            // セクション1: 材料
            if (currentPost.getIngredients() != null && !currentPost.getIngredients().isEmpty()) {
                binding.ingredientsContainer.setVisibility(View.VISIBLE);
                binding.ingredientsText.setText(currentPost.getIngredients());
            } else {
                binding.ingredientsContainer.setVisibility(View.GONE);
            }

            // セクション2: 手順
            if (currentPost.getSteps() != null && !currentPost.getSteps().isEmpty()) {
                binding.stepsContainer.setVisibility(View.VISIBLE);
                binding.stepsText.setText(currentPost.getSteps());
            } else {
                binding.stepsContainer.setVisibility(View.GONE);
            }

            // セクション3: エピソード
            if (currentPost.getEpisode() != null && !currentPost.getEpisode().isEmpty()) {
                binding.episodeContainer.setVisibility(View.VISIBLE);
                binding.episodeText.setText(currentPost.getEpisode());
            } else {
                binding.episodeContainer.setVisibility(View.GONE);
            }

            updateLikeButtonState();
            updateSaveButtonState();
            renderComments();
        }
    }

    /**
     * コメント一覧の動的描画（専用デザイン item_comment.xml を使用）
     */
    private void renderComments() {
        binding.commentsContainer.removeAllViews();
        if (currentPost == null || currentPost.getComments() == null || currentPost.getComments().isEmpty()) {
            binding.noCommentsText.setVisibility(View.VISIBLE);
            return;
        }

        binding.noCommentsText.setVisibility(View.GONE);
        List<Comment> comments = currentPost.getComments();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN);

        for (Comment c : comments) {
            View commentCard = LayoutInflater.from(this).inflate(R.layout.item_comment, binding.commentsContainer, false);
            TextView userNameText = commentCard.findViewById(R.id.comment_user_name);
            TextView userCountryText = commentCard.findViewById(R.id.comment_user_country);
            TextView commentDateText = commentCard.findViewById(R.id.comment_date);
            TextView commentBodyText = commentCard.findViewById(R.id.comment_text);

            userNameText.setText(c.getUserName());
            userCountryText.setText(LanguageUtils.formatCountry(this, c.getUserCountry()));
            if (c.getCreatedAt() > 0) {
                commentDateText.setText(sdf.format(new Date(c.getCreatedAt())));
            } else {
                commentDateText.setText("");
            }
            commentBodyText.setText(c.getCommentText());

            binding.commentsContainer.addView(commentCard);
        }
    }

    /**
     * いいねボタンの表示更新
     */
    private void updateLikeButtonState() {
        if (currentPost.isLiked()) {
            binding.detailLikeButton.setText("♥ " + currentPost.getLikeCount());
            binding.detailLikeButton.setTextColor(0xFFD32F2F);
        } else {
            binding.detailLikeButton.setText("♡ " + currentPost.getLikeCount());
            binding.detailLikeButton.setTextColor(0xFFE53935);
        }
    }

    /**
     * ブックマーク保存ボタンの表示更新
     */
    private void updateSaveButtonState() {
        if (currentPost.isSaved()) {
            binding.detailSaveButton.setText(R.string.btn_saved);
            binding.detailSaveButton.setTextColor(0xFFF57C00);
        } else {
            binding.detailSaveButton.setText(R.string.btn_save);
            binding.detailSaveButton.setTextColor(0xFFF57C00);
        }
    }

    /**
     * 画面上の各種クリックイベント（編集、共有、翻訳、いいね、保存、コメント送信、投稿者プロフ遷移）
     */
    private void setupListeners() {
        binding.backButton.setOnClickListener(v -> finish());

        // 投稿の編集ボタン
        binding.detailEditButton.setOnClickListener(v -> {
            if (currentPost != null) {
                Intent editIntent = new Intent(DisplayPost.this, CreatePost.class);
                editIntent.putExtra("editPost", currentPost);
                startActivity(editIntent);
            }
        });

        // SNS共有（シェア）ボタン
        binding.detailShareButton.setOnClickListener(v -> {
            if (currentPost != null) {
                String shareText = "【" + getString(R.string.app_name) + "】" + currentPost.getTitle() + " (" + LanguageUtils.formatCountry(this, currentPost.getCountry()) + ")\n"
                        + "Chef: " + currentPost.getUserName() + "\n";
                Intent shareIntent = new Intent(Intent.ACTION_SEND);
                shareIntent.setType("text/plain");
                shareIntent.putExtra(Intent.EXTRA_TEXT, shareText);
                startActivity(Intent.createChooser(shareIntent, getString(R.string.btn_share)));
            }
        });

        // 🌐 Google自動翻訳ボタン
        binding.detailTranslateButton.setOnClickListener(v -> {
            if (currentPost != null) {
                String contentToTranslate = currentPost.getTitle() + " "
                        + (currentPost.getIngredients() != null ? currentPost.getIngredients() : "") + " "
                        + (currentPost.getEpisode() != null ? currentPost.getEpisode() : "");
                String url = "https://translate.google.com/?sl=auto&tl=en&text=" + Uri.encode(contentToTranslate);
                try {
                    Intent translateIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                    startActivity(translateIntent);
                } catch (Exception e) {
                    Toast.makeText(this, R.string.toast_translation_failed, Toast.LENGTH_SHORT).show();
                }
            }
        });

        // いいねボタン処理
        binding.detailLikeButton.setOnClickListener(v -> {
            if (currentPost != null) {
                currentPost.setLiked(!currentPost.isLiked());
                if (currentPost.isLiked()) {
                    currentPost.setLikeCount(currentPost.getLikeCount() + 1);
                } else {
                    currentPost.setLikeCount(Math.max(0, currentPost.getLikeCount() - 1));
                }
                FirebaseRepository.getInstance().updatePost(currentPost);
                updateLikeButtonState();
            }
        });

        // ブックマーク保存ボタン処理
        binding.detailSaveButton.setOnClickListener(v -> {
            if (currentPost != null) {
                currentPost.setSaved(!currentPost.isSaved());
                FirebaseRepository.getInstance().updatePost(currentPost);
                updateSaveButtonState();
            }
        });

        // コメント送信ボタン処理
        binding.sendCommentButton.setOnClickListener(v -> {
            String commentStr = binding.commentEditText.getText().toString().trim();
            if (commentStr.isEmpty()) {
                Toast.makeText(this, R.string.toast_enter_comment, Toast.LENGTH_SHORT).show();
                return;
            }

            User user = FirebaseRepository.getInstance().getCurrentUser();
            String name = user.getName() != null && !user.getName().isEmpty() ? user.getName() : "Guest";
            String country = user.getCountry() != null && !user.getCountry().isEmpty() ? user.getCountry() : "Other";

            Comment newComment = new Comment("c_" + System.currentTimeMillis(), name, country, commentStr, System.currentTimeMillis());
            currentPost.addComment(newComment);
            FirebaseRepository.getInstance().updatePost(currentPost);

            binding.commentEditText.setText("");
            Toast.makeText(this, R.string.toast_comment_posted, Toast.LENGTH_SHORT).show();
            renderComments();
        });

        // 投稿者カードをタップしてユーザー詳細画面を表示
        binding.userInfoCard.setOnClickListener(v -> {
            if (currentPost != null) {
                User author = new User(
                        currentPost.getUserId(),
                        currentPost.getUserName(),
                        currentPost.getUserCountry(),
                        "",
                        currentPost.getUserSnsAccounts()
                );
                Intent intent = new Intent(DisplayPost.this, DisplayUser.class);
                intent.putExtra("user", author);
                startActivity(intent);
            }
        });

        // ユーザ情報画面への遷移
        binding.userImage.setOnClickListener(view -> {
            var intent = new Intent(this, DisplayUser.class);
            startActivity(intent);
        });

        // 戻る
        binding.buttonMenu1.setOnClickListener(view -> {
            finish();
        });
    }
}