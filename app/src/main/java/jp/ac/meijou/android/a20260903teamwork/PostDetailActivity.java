package jp.ac.meijou.android.a20260903teamwork;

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
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityPostDetailBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostDetail;
import jp.ac.meijou.android.a20260903teamwork.model.Ingredient;
import jp.ac.meijou.android.a20260903teamwork.model.IngredientSubstitution;
import jp.ac.meijou.android.a20260903teamwork.model.RecipeStep;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class PostDetailActivity extends AppCompatActivity {
    public static final String EXTRA_POST_ID = "post_id";

    private final PostRepository postRepository = new PostRepository();
    private final UserRepository userRepository = new UserRepository();
    private final FavoriteRepository favoriteRepository = new FavoriteRepository();
    private final StorageRepository storageRepository = new StorageRepository();
    private ActivityPostDetailBinding binding;
    private FirebaseUser currentUser;
    private String postId;
    private FoodPostDetail post;
    private boolean favorite;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityPostDetailBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        getWindow().setStatusBarColor(getColor(R.color.foodlink_warm_ivory));
        getWindow().setNavigationBarColor(getColor(R.color.foodlink_warm_ivory));
        ViewCompat.setOnApplyWindowInsetsListener(binding.postDetailRoot, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthFlowRouter.openAndClear(this, WelcomeActivity.class);
            return;
        }
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        if (postId == null || postId.isBlank()) {
            showNotFound();
            return;
        }

        binding.detailBackButton.setOnClickListener(view -> finish());
        binding.detailRetryButton.setOnClickListener(view -> loadPost());
        binding.favoriteButton.setOnClickListener(view -> toggleFavorite());
        binding.commentsButton.setOnClickListener(view -> openComments());
        binding.authorButton.setOnClickListener(view -> openAuthorProfile());
        binding.editPostButton.setOnClickListener(view -> openEditPost());
        binding.deletePostButton.setOnClickListener(view -> confirmDelete());
        binding.reportPostButton.setOnClickListener(view -> {
            if (post != null) ReportDialog.show(this, "post", postId, post.authorId);
        });
        loadPost();
    }

    private void loadPost() {
        showLoading();
        postRepository.loadPost(postId, new PostRepository.DetailCallback() {
            @Override
            public void onSuccess(FoodPostDetail loadedPost) {
                post = loadedPost;
                bindPost();
                loadAuthor();
                loadFavorite();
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

    private void bindPost() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.VISIBLE);
        Glide.with(this).load(post.imageUrl).placeholder(R.drawable.ic_food_placeholder)
                .error(R.drawable.ic_food_placeholder).centerCrop().into(binding.detailImage);
        binding.detailCountry.setText(CountryNames.join(post.countryCodes));
        binding.detailTitle.setText(post.title);
        binding.detailLocalName.setText(post.localName);
        binding.detailLocalName.setVisibility(post.localName.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailPronunciation.setText(post.pronunciation);
        binding.detailPronunciation.setVisibility(post.pronunciation.isBlank() ? View.GONE : View.VISIBLE);
        binding.detailRegion.setText(post.region);
        binding.detailRegion.setVisibility(post.region.isBlank() ? View.GONE : View.VISIBLE);
        binding.recipeInfo.setVisibility(post.steps.isEmpty() ? View.GONE : View.VISIBLE);
        binding.detailTime.setText(post.cookingMinutes > 0 ? "◷  " + post.cookingMinutes + "分" : "◷  時間未設定");
        binding.detailDifficulty.setText("▥  " + difficultyLabel(post.difficulty));
        binding.detailServings.setText("♙  " + post.servings + "人分");
        binding.detailCategory.setText(post.category);
        binding.detailStory.setText(post.story);
        binding.detailOccasions.setText(formatOccasions());
        binding.detailOccasions.setVisibility(post.mealOccasions.isEmpty() ? View.GONE : View.VISIBLE);
        bindRecipe();
        boolean owner = currentUser.getUid().equals(post.authorId);
        binding.ownerActions.setVisibility(owner ? View.VISIBLE : View.GONE);
        binding.reportPostButton.setVisibility(owner ? View.GONE : View.VISIBLE);
    }

    private void bindRecipe() {
        binding.ingredientsContainer.removeAllViews();
        binding.stepsContainer.removeAllViews();
        binding.substitutionsContainer.removeAllViews();
        for (Ingredient ingredient : post.ingredients) {
            String text = ingredient.amount.isBlank() ? ingredient.name
                    : ingredient.name + "　" + ingredient.amount + ingredient.unit;
            addLine(binding.ingredientsContainer, "• " + text);
        }
        for (RecipeStep recipeStep : post.steps) {
            if (!recipeStep.imageUrl.isBlank()) {
                android.widget.ImageView photo = new android.widget.ImageView(this);
                photo.setAdjustViewBounds(true);
                binding.stepsContainer.addView(photo);
                Glide.with(this).load(recipeStep.imageUrl).into(photo);
            }
            addLine(binding.stepsContainer, recipeStep.order + ".  " + recipeStep.body);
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
                R.string.available_countries, CountryNames.join(substitution.availableCountryCodes));
        card.addView(content);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        params.bottomMargin = dp(12); binding.substitutionsContainer.addView(card, params);
    }

    private String difficultyLabel(String value) {
        if ("easy".equals(value)) return "かんたん";
        if ("hard".equals(value)) return "しっかり";
        return "ふつう";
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

    private void addLine(LinearLayout container, String value) {
        TextView text = new TextView(this);
        text.setText(value);
        text.setTextAppearance(R.style.TextAppearance_FoodLink_Body);
        text.setPadding(0, dp(6), 0, dp(6));
        container.addView(text, new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private String formatOccasions() {
        Map<String, String> labels = new HashMap<>();
        labels.put("breakfast", "朝食"); labels.put("lunch", "昼食");
        labels.put("dinner", "夕食"); labels.put("celebration", "お祝い");
        labels.put("snack", "おやつ"); labels.put("everyday", "日常食");
        StringBuilder result = new StringBuilder();
        for (String occasion : post.mealOccasions) {
            if (result.length() > 0) result.append("・");
            result.append(labels.getOrDefault(occasion, occasion));
        }
        return result.toString();
    }

    private void loadAuthor() {
        userRepository.loadDisplayName(post.authorId, name -> binding.authorButton.setText(
                getString(R.string.posted_by, name)));
    }

    private void loadFavorite() {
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

    private void openComments() {
        if (post == null) return;
        android.content.Intent intent = new android.content.Intent(this, CommentsActivity.class);
        intent.putExtra(CommentsActivity.EXTRA_POST_ID, postId);
        intent.putExtra(CommentsActivity.EXTRA_POST_AUTHOR_ID, post.authorId);
        startActivity(intent);
    }

    private void openAuthorProfile() {
        if (post == null || post.authorId.isBlank()) return;
        android.content.Intent intent = new android.content.Intent(this, ProfileActivity.class);
        intent.putExtra(ProfileActivity.EXTRA_USER_ID, post.authorId);
        startActivity(intent);
    }

    private void openEditPost() {
        if (post == null || !currentUser.getUid().equals(post.authorId)) return;
        android.content.Intent intent = new android.content.Intent(this, CreatePostActivity.class);
        intent.putExtra(CreatePostActivity.EXTRA_EDIT_POST_ID, postId);
        startActivity(intent);
    }

    @Override protected void onRestart() {
        super.onRestart();
        if (postId != null && !postId.isBlank()) loadPost();
    }

    private void loadCommentCount() {
        if (postId == null || postId.isBlank()) return;
        new jp.ac.meijou.android.a20260903teamwork.data.CommentRepository()
                .count(postId, new jp.ac.meijou.android.a20260903teamwork.data.CommentRepository.CountCallback() {
                    @Override
                    public void onLoaded(long count) {
                        binding.commentsButton.setText(getString(R.string.comments_with_count, count));
                    }

                    @Override
                    public void onFailure() {
                        binding.commentsButton.setText(R.string.comments);
                    }
                });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadCommentCount();
    }

    private void toggleFavorite() {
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
        binding.favoriteButton.setText("");
        binding.favoriteButton.setIconResource(favorite ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline);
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
        binding.deletePostButton.setEnabled(false);
        postRepository.deletePost(postId, successful -> {
            if (successful) {
                storageRepository.deletePostImage(currentUser.getUid(), postId);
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
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.GONE);
    }

    private void showError() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.GONE);
        binding.detailError.setVisibility(View.VISIBLE);
        binding.detailNotFound.setVisibility(View.GONE);
    }

    private void showNotFound() {
        binding.detailLoading.setVisibility(View.GONE);
        binding.detailContent.setVisibility(View.GONE);
        binding.detailError.setVisibility(View.GONE);
        binding.detailNotFound.setVisibility(View.VISIBLE);
    }

    @Override
    protected void onDestroy() {
        storageRepository.shutdown();
        super.onDestroy();
    }
}
