package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

import java.util.HashMap;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.data.FavoriteRepository;
import jp.ac.meijou.android.a20260903teamwork.data.LikeRepository;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityPostDetailBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostDetail;
import jp.ac.meijou.android.a20260903teamwork.model.Ingredient;
import jp.ac.meijou.android.a20260903teamwork.model.IngredientSubstitution;
import jp.ac.meijou.android.a20260903teamwork.model.RecipeStep;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class PostDetailActivity extends AppCompatActivity {
    public static final String EXTRA_POST_ID = "post_id";

    private final PostRepository postRepository = new PostRepository();
    private final UserRepository userRepository = new UserRepository();
    private final FavoriteRepository favoriteRepository = new FavoriteRepository();
    private final LikeRepository likeRepository = new LikeRepository();
    private final StorageRepository storageRepository = new StorageRepository();
    private ActivityPostDetailBinding binding;
    private FirebaseUser currentUser;
    private String postId;
    private FoodPostDetail post;
    private boolean favorite;
    private boolean liked;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityPostDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.translationBar.restore(savedInstanceState);
        binding.translationBar.setAvailable(false);
        getWindow().setStatusBarColor(getColor(R.color.foodlink_warm_ivory));
        getWindow().setNavigationBarColor(getColor(R.color.foodlink_warm_ivory));
        ViewCompat.setOnApplyWindowInsetsListener(binding.postDetailRoot, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        binding.detailBackButton.setOnClickListener(view -> finish());
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isBlank() || postId.contains("/")) {
            showNotFound();
            return;
        }

        binding.detailRetryButton.setOnClickListener(view -> loadPost());
        binding.favoriteButton.setOnClickListener(view -> toggleFavorite());
        binding.likeButton.setOnClickListener(view -> toggleLike());
        binding.shareButton.setOnClickListener(view -> shareRecipe());
        binding.authorButton.setOnClickListener(view -> openAuthorProfile());
        binding.createReview.setOnClickListener(view -> {
            if (!requireAccount() || post == null) return;
            if (getSupportFragmentManager().findFragmentByTag("compose") == null) {
                MadeItDialog.forDish(postId, post.title).show(getSupportFragmentManager(), "compose");
            }
        });
        binding.editPostButton.setOnClickListener(view -> openEditPost());
        binding.deletePostButton.setOnClickListener(view -> confirmDelete());
        loadPost();
    }

    private void loadPost() {
        showLoading();
        postRepository.loadPost(postId, new PostRepository.DetailCallback() {
            @Override
            public void onSuccess(FoodPostDetail loadedPost) {
                if (isDestroyed() || isFinishing()) return;
                post = loadedPost;
                bindPost();
                loadAuthor();
                loadFavorite();
                loadLike();
                showReports();
            }

            @Override
            public void onNotFound() {
                showNotFound();
            }

            @Override
            public void onFailure() {
                showError();
            }
        });
    }

    private boolean requireAccount() {
        if (currentUser != null && currentUser.getUid().equals(FirebaseAuth.getInstance().getUid())) return true;
        GuestGate.openLogin(this);
        return false;
    }

    private void showReports() {
        var manager = getSupportFragmentManager();
        if (manager.isStateSaved() || manager.findFragmentById(R.id.detail_reviews) != null) return;
        manager.beginTransaction().replace(R.id.detail_reviews, MadeItFragment.forPost(postId)).commit();
    }

    private void bindPost() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.VISIBLE);
        binding.shareButton.setVisibility(View.VISIBLE);
        binding.translationBar.setAvailable(true);
        Glide.with(this).load(post.imageUrl).placeholder(R.drawable.ic_food_placeholder)
                .error(R.drawable.ic_food_placeholder).centerCrop().into(binding.detailImage);
        binding.detailCountry.setVisibility(post.countryCodes.isEmpty() ? View.INVISIBLE : View.VISIBLE);
        binding.detailCountry.setText(CountryNames.join(post.countryCodes, getResources().getConfiguration().getLocales().get(0)));
        binding.detailTitle.setText(post.title);

        // 調理時間 ＆ 難易度タグ表示
        String timeStr = LanguageUtils.formatCookingTime(this, post.cookingTime);
        String diffStr = LanguageUtils.formatDifficulty(this, post.difficulty);
        StringBuilder tags = new StringBuilder();
        if (!timeStr.isEmpty()) tags.append(timeStr);
        if (!diffStr.isEmpty()) {
            if (tags.length() > 0) tags.append("  |  ");
            tags.append(diffStr);
        }
        if (tags.length() > 0) {
            binding.detailCookingTags.setVisibility(View.VISIBLE);
            binding.detailCookingTags.setText(tags.toString());
        } else {
            binding.detailCookingTags.setVisibility(View.GONE);
        }

        binding.detailLocalName.setText(post.localName);
        binding.detailLocalName.setVisibility(post.localName.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailPronunciation.setText(post.pronunciation);
        binding.detailPronunciation.setVisibility(post.pronunciation.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailRegion.setText(post.region);
        binding.detailRegion.setVisibility(post.region.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailServings.setText(getString(R.string.made_it_detail_servings, post.servings));
        binding.detailCategory.setText(post.category);
        binding.detailCategory.setVisibility(post.category.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailStory.setText(post.story);
        binding.detailStory.setVisibility(post.story.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailTips.setText(post.tips);
        binding.detailTipsSection.setVisibility(post.tips.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailOccasions.setText(formatOccasions());
        binding.detailOccasions.setVisibility(post.mealOccasions.isEmpty() ? View.GONE : View.VISIBLE);
        var translation = new PostTranslation(binding.translationBar)
                .add(binding.detailTitle).add(binding.detailStory).add(binding.detailTips);
        bindRecipe(translation);
        translation.start();
        boolean owner = currentUser != null && currentUser.getUid().equals(post.authorId);
        binding.ownerActions.setVisibility(owner ? View.VISIBLE : View.GONE);
        binding.createReview.setVisibility(owner ? View.GONE : View.VISIBLE);
    }

    // Shares the text on the screen, so the reader's choice of original or translation is kept.
    private void shareRecipe() {
        String title = binding.detailTitle.getText().toString();
        java.util.List<String> steps = lines(binding.stepsContainer);
        boolean translated = !title.equals(post.title)
                || !steps.isEmpty() && !steps.get(0).endsWith(post.steps.get(0).body);
        String footer = getString(R.string.share_footer);
        if (translated) footer += "\n" + getString(R.string.share_translated);
        String text = RecipeShare.text(title, binding.detailCountry.getText().toString(),
                getString(R.string.share_ingredients, getString(R.string.ingredients_title), binding.detailServings.getText()),
                lines(binding.ingredientsContainer), getString(R.string.how_to_make), steps, footer);
        Intent send = new Intent(Intent.ACTION_SEND).setType("text/plain")
                .putExtra(Intent.EXTRA_SUBJECT, title).putExtra(Intent.EXTRA_TEXT, text);
        startActivity(Intent.createChooser(send, getString(R.string.share_recipe)));
    }

    private static java.util.List<String> lines(LinearLayout container) {
        java.util.List<String> lines = new java.util.ArrayList<>();
        for (int i = 0; i < container.getChildCount(); i++) {
            if (container.getChildAt(i) instanceof TextView line) lines.add(line.getText().toString());
        }
        return lines;
    }

    private void bindRecipe(PostTranslation translation) {
        binding.ingredientsContainer.removeAllViews();
        binding.stepsContainer.removeAllViews();
        binding.substitutionsContainer.removeAllViews();
        for (Ingredient ingredient : post.ingredients) {
            String amount = ingredient.amount.isBlank() ? "" : "　" + ingredient.amount + ingredient.unit;
            translation.add(addLine(binding.ingredientsContainer, "• " + ingredient.name + amount),
                    ingredient.name, "• ", amount);
        }
        for (RecipeStep recipeStep : post.steps) {
            if (!recipeStep.imageUrl.isBlank()) {
                android.widget.ImageView photo = new android.widget.ImageView(this);
                photo.setAdjustViewBounds(true);
                binding.stepsContainer.addView(photo);
                Glide.with(this).load(recipeStep.imageUrl).into(photo);
            }
            String prefix = recipeStep.order + ".  ";
            translation.add(addLine(binding.stepsContainer, prefix + recipeStep.body), recipeStep.body, prefix, "");
        }
        for (IngredientSubstitution substitution : post.substitutions) {
            addSubstitutionCard(substitution);
        }
        binding.ingredientsSection.setVisibility(post.ingredients.isEmpty() ? View.GONE : View.VISIBLE);
        binding.stepsSection.setVisibility(post.steps.isEmpty() ? View.GONE : View.VISIBLE);
        binding.substitutionsSection.setVisibility(post.substitutions.isEmpty() ? View.GONE : View.VISIBLE);
        binding.noRecipeMessage.setVisibility(post.ingredients.isEmpty() && post.steps.isEmpty()
                ? View.VISIBLE : View.GONE);
    }

    private void addSubstitutionCard(IngredientSubstitution substitution) {
        MaterialCardView card = new MaterialCardView(this);
        card.setCardBackgroundColor(getColor(R.color.foodlink_surface));
        card.setStrokeColor(getColor(R.color.foodlink_outline));
        card.setStrokeWidth(dp(1)); card.setRadius(dp(16));
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(dp(16), dp(16), dp(16), dp(16));
        TextView title = substitutionText(substitution.originalIngredient + "  →  "
                + substitution.substituteIngredient, R.style.TextAppearance_FoodLink_Section);
        content.addView(title);
        addSubstitutionField(content, R.string.amount_guide, substitution.amountGuide);
        addSubstitutionField(content, R.string.flavor_difference, substitution.difference);
        addSubstitutionField(content, R.string.substitution_caution, substitution.note);
        if (!substitution.availableCountryCodes.isEmpty()) addSubstitutionField(content,
                R.string.available_countries, CountryNames.join(substitution.availableCountryCodes, getResources().getConfiguration().getLocales().get(0)));
        card.addView(content);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12); binding.substitutionsContainer.addView(card, params);
    }

    private void addSubstitutionField(LinearLayout container, int labelId, String value) {
        if (value == null || value.isBlank()) return;
        TextView text = substitutionText(getString(labelId) + "：" + value,
                R.style.TextAppearance_FoodLink_Body);
        text.setPadding(0, dp(10), 0, 0); container.addView(text);
    }

    private TextView substitutionText(String value, int appearance) {
        TextView text = new TextView(this); text.setText(value); text.setTextAppearance(appearance);
        return text;
    }

    private TextView addLine(LinearLayout container, String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextAppearance(R.style.TextAppearance_FoodLink_Body);
        text.setPadding(0, dp(6), 0, dp(6));
        container.addView(text, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        return text;
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String formatOccasions() {
        Map<String, String> labels = new HashMap<>();
        labels.put("breakfast", "朝食"); labels.put("lunch", "昼食");
        labels.put("dinner", "夕食"); labels.put("celebration", "お祝い");
        labels.put("snack", "おやつ"); labels.put("everyday", "日常食");
        if ("en".equals(getResources().getConfiguration().getLocales().get(0).getLanguage())) return String.join(", ", post.mealOccasions);
        StringBuilder result = new StringBuilder();
        for (String occasion : post.mealOccasions) {
            if (result.length() > 0) result.append("・");
            result.append(labels.getOrDefault(occasion, occasion));
        }
        return result.toString();
    }

    private void loadAuthor() {
        binding.detailFollow.setVisibility(View.GONE);
        binding.authorButton.setEnabled(false);
        if (post.authorId.isBlank() || post.authorId.contains("/")) return;
        userRepository.loadProfile(post.authorId, new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) {
                if (isFinishing() || isDestroyed()) return;
                binding.authorButton.setEnabled(true);
                binding.authorName.setText(profile.displayName.isBlank()
                        ? getString(R.string.foodlink_member) : profile.displayName);
                Glide.with(PostDetailActivity.this).load(profile.photoUrl).circleCrop()
                        .placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile)
                        .into(binding.authorAvatar);
                if (currentUser == null || !currentUser.getUid().equals(post.authorId)) {
                    binding.detailFollow.setVisibility(View.VISIBLE);
                    FollowButton.bind(PostDetailActivity.this, binding.detailFollow, post.authorId);
                }
            }
            @Override public void onNotFound() { binding.authorName.setText(R.string.made_it_deleted_user); }
            @Override public void onFailure() { binding.authorName.setText(R.string.foodlink_member); }
        });
    }

    private void loadFavorite() {
        if (currentUser == null) {
            favorite = false;
            updateFavoriteButton();
            return;
        }
        binding.favoriteButton.setEnabled(false);
        favoriteRepository.isFavorite(currentUser.getUid(), postId,
                new FavoriteRepository.StatusCallback() {
                    @Override
                    public void onLoaded(boolean loadedFavorite) {
                        favorite = loadedFavorite;
                        updateFavoriteButton();
                    }

                    @Override
                    public void onFailure() {
                        binding.favoriteButton.setEnabled(false);
                    }
                });
    }

    private boolean ownDish() {
        return currentUser != null && currentUser.getUid().equals(post.authorId);
    }

    private void loadLike() {
        liked = false;
        showLike();
        if (currentUser == null || ownDish()) return;
        binding.likeButton.setEnabled(false);
        likeRepository.isLiked(currentUser.getUid(), postId, new FavoriteRepository.StatusCallback() {
            @Override public void onLoaded(boolean loaded) {
                liked = loaded;
                showLike();
            }
            @Override public void onFailure() { binding.likeButton.setEnabled(false); }
        });
    }

    private void toggleLike() {
        if (post == null || !requireAccount()) return;
        if (ownDish()) {
            Toast.makeText(this, R.string.like_own_dish, Toast.LENGTH_SHORT).show();
            return;
        }
        FoodPostDetail target = post;
        boolean requested = !liked;
        binding.likeButton.setEnabled(false);
        likeRepository.setLiked(currentUser.getUid(), postId, requested, successful -> {
            if (successful) {
                target.likeCount += requested ? 1 : -1;
                LikeRepository.remember(postId, target.likeCount);
                if (target == post) liked = requested;
            } else Toast.makeText(this, R.string.like_failed, Toast.LENGTH_LONG).show();
            showLike();
        });
    }

    private void showLike() {
        binding.likeButton.setEnabled(true);
        LikeView.show(binding.likeButton, liked, post.likeCount);
    }

    private void openAuthorProfile() {
        if (post == null || post.authorId.isBlank()) return;
        android.content.Intent intent = new android.content.Intent(this, ProfileActivity.class);
        intent.putExtra(ProfileActivity.EXTRA_USER_ID, post.authorId);
        startActivity(intent);
    }

    private void openEditPost() {
        if (post == null || !requireAccount() || !currentUser.getUid().equals(post.authorId)) return;
        android.content.Intent intent = new android.content.Intent(this, CreatePostActivity.class);
        intent.putExtra(CreatePostActivity.EXTRA_EDIT_POST_ID, postId);
        startActivity(intent);
    }

    @Override protected void onRestart() {
        super.onRestart();
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (postId != null && !postId.isBlank() && !postId.contains("/")) loadPost();
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        binding.translationBar.save(out);
        super.onSaveInstanceState(out);
    }

    @Override protected void onResumeFragments() {
        super.onResumeFragments();
        if (post != null) showReports();
    }

    private void toggleFavorite() {
        if (!requireAccount()) return;
        binding.favoriteButton.setEnabled(false);
        boolean requested = !favorite;
        favoriteRepository.setFavorite(currentUser.getUid(), postId, requested, successful -> {
            binding.favoriteButton.setEnabled(true);
            if (successful) {
                favorite = requested;
                updateFavoriteButton();
            } else {
                Toast.makeText(this, R.string.favorite_update_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void updateFavoriteButton() {
        binding.favoriteButton.setEnabled(true);
        binding.favoriteButton.setVisibility(View.VISIBLE);
        binding.favoriteButton.setIconResource(favorite ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark_outline);
        binding.favoriteButton.setIconTintResource(favorite ? R.color.foodlink_terracotta : R.color.foodlink_indigo);
        binding.favoriteButton.setContentDescription(getString(
                favorite ? R.string.saved : R.string.save_to_favorites));
    }

    private void confirmDelete() {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_post_title)
                .setMessage(R.string.delete_post_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) -> deletePost())
                .show();
    }

    private void deletePost() {
        if (!requireAccount()) return;
        binding.deletePostButton.setEnabled(false);
        postRepository.deletePost(postId, successful -> {
            if (successful) {
                var app = getApplicationContext();
                storageRepository.deletePostImages(currentUser.getUid(), postId, ok -> {
                    if (!ok) Toast.makeText(app, R.string.delete_photo_error, Toast.LENGTH_LONG).show();
                });
                Toast.makeText(this, R.string.post_deleted, Toast.LENGTH_LONG).show();
                finish();
            } else {
                binding.deletePostButton.setEnabled(true);
                Toast.makeText(this, R.string.post_delete_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void showLoading() {
        binding.detailLoading.setVisibility(View.VISIBLE);
        binding.detailContent.setVisibility(View.GONE);
        binding.translationBar.setAvailable(false);
        binding.favoriteButton.setVisibility(View.INVISIBLE);
        binding.shareButton.setVisibility(View.INVISIBLE);
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.GONE);
    }

    private void showError() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.GONE);
        binding.translationBar.setAvailable(false);
        binding.favoriteButton.setVisibility(View.INVISIBLE);
        binding.shareButton.setVisibility(View.INVISIBLE);
        binding.detailError.setVisibility(View.VISIBLE);
        binding.detailNotFound.setVisibility(View.GONE);
    }

    private void showNotFound() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.GONE);
        binding.translationBar.setAvailable(false);
        binding.favoriteButton.setVisibility(View.INVISIBLE);
        binding.shareButton.setVisibility(View.INVISIBLE);
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        storageRepository.shutdown();
        super.onDestroy();
    }
}