package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.os.Bundle;
import androidx.core.os.BundleCompat;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityCreateFoodPostBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPost;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostDetail;
import jp.ac.meijou.android.a20260903teamwork.model.Ingredient;
import jp.ac.meijou.android.a20260903teamwork.model.RecipeStep;

public class CreatePostActivity extends AppCompatActivity {
    public static final String EXTRA_EDIT_POST_ID = "editPostId";
    private ActivityCreateFoodPostBinding binding;
    private final List<View> ingredientRows = new ArrayList<>();
    private final List<View> stepRows = new ArrayList<>();
    private final Map<View, Uri> stepImages = new HashMap<>();
    private final PostRepository posts = new PostRepository();
    private final StorageRepository storage = new StorageRepository();
    private Uri coverUri;
    private View pendingStep;
    private String countryCode = "";
    private String cookingTime = "";
    private String difficulty = "";
    private FoodPost publishingPost;
    private String publishingPostId;
    private String editPostId = "";
    private String existingCoverUrl = "";
    private boolean editLoaded;
    private final ArrayList<String> originalImages = new ArrayList<>();

    private final ActivityResultLauncher<String> coverPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                coverUri = uri;
                showCover(uri);
            });
    private final ActivityResultLauncher<String> stepPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || pendingStep == null) return;
                setStepPhoto(pendingStep, uri);
                pendingStep = null;
            });

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> countryPicker =
            CountryPickerActivity.register(this, code -> {
                countryCode = code;
                CountryPickerActivity.display(binding.countrySelect, code);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityCreateFoodPostBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        CountryPickerActivity.display(binding.countrySelect, countryCode);
        setupSpinners();
        binding.backButton.setOnClickListener(v -> finish());
        binding.photoCard.setOnClickListener(v -> coverPicker.launch("image/*"));
        binding.countrySelect.setOnClickListener(v -> countryPicker.launch(
                CountryPickerActivity.intent(this, CountryPickerActivity.Mode.DISH, countryCode)));
        binding.cookingTimeSelect.setOnClickListener(v -> choose(R.string.cooking_time_optional, R.array.cooking_time_array,
                cookingTime, LanguageUtils::formatCookingTime, value -> { cookingTime = value; showTags(); }));
        binding.difficultySelect.setOnClickListener(v -> choose(R.string.difficulty_optional, R.array.difficulty_array,
                difficulty, LanguageUtils::formatDifficulty, value -> { difficulty = value; showTags(); }));
        binding.addIngredientButton.setOnClickListener(v -> addIngredient());
        binding.addStepButton.setOnClickListener(v -> addStep());
        binding.publishButton.setOnClickListener(v -> publish());
        editPostId = getIntent().getStringExtra(EXTRA_EDIT_POST_ID);
        if (editPostId == null) editPostId = "";
        if (!editPostId.isBlank()) binding.formTitle.setText(getString(R.string.msg_edit_dish));
        if (state != null && (editPostId.isBlank() || state.getBoolean("editLoaded"))) {
            restoreForm(state);
        } else if (editPostId.isBlank()) {
            addIngredient(); addIngredient(); addStep();
        } else {
            loadPostForEditing();
        }
    }

    private void setupSpinners() {
        ArrayAdapter<CharSequence> timeAdapter = ArrayAdapter.createFromResource(
                this, R.array.cooking_time_array, android.R.layout.simple_spinner_item);
        timeAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.cookingTimeSpinner.setAdapter(timeAdapter);

        ArrayAdapter<CharSequence> diffAdapter = ArrayAdapter.createFromResource(
                this, R.array.difficulty_array, android.R.layout.simple_spinner_item);
        diffAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        binding.difficultySpinner.setAdapter(diffAdapter);
    }

    // Repeated rows share view IDs, so their text is saved here instead of by the framework.
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("editLoaded", editLoaded);
        out.putString("country", countryCode);
        out.putString("cookingTime", cookingTime);
        out.putString("difficulty", difficulty);
        out.putString("cover", coverUri == null ? "" : coverUri.toString());
        out.putString("existingCover", existingCoverUrl);
        out.putStringArrayList("originalImages", originalImages);
        out.putInt("pendingStep", stepRows.indexOf(pendingStep));
        ArrayList<Bundle> ingredients = new ArrayList<>();
        for (View row : ingredientRows) {
            Bundle item = new Bundle();
            item.putString("name", text(row.findViewById(R.id.ingredient_name)));
            item.putString("amount", text(row.findViewById(R.id.ingredient_amount)));
            ingredients.add(item);
        }
        out.putParcelableArrayList("ingredients", ingredients);
        ArrayList<Bundle> steps = new ArrayList<>();
        for (View row : stepRows) {
            Bundle item = new Bundle();
            item.putString("body", text(row.findViewById(R.id.step_body)));
            Uri photo = stepImages.get(row);
            item.putString("photo", photo == null ? "" : photo.toString());
            if (row.getTag() instanceof RecipeStep original) {
                item.putString("id", original.id);
                item.putString("title", original.title);
                item.putString("imageUrl", original.imageUrl);
            }
            steps.add(item);
        }
        out.putParcelableArrayList("steps", steps);
    }

    private void restoreForm(Bundle state) {
        editLoaded = state.getBoolean("editLoaded");
        countryCode = state.getString("country", "");
        cookingTime = state.getString("cookingTime", "");
        difficulty = state.getString("difficulty", "");
        showTags();
        CountryPickerActivity.display(binding.countrySelect, countryCode);
        existingCoverUrl = state.getString("existingCover", "");
        String cover = state.getString("cover", "");
        if (!cover.isEmpty()) coverUri = Uri.parse(cover);
        if (coverUri != null) showCover(coverUri);
        else if (!existingCoverUrl.isBlank()) showCover(existingCoverUrl);
        List<String> images = state.getStringArrayList("originalImages");
        if (images != null) for (String url : images) rememberOriginal(url);
        List<Bundle> ingredients = BundleCompat.getParcelableArrayList(state, "ingredients", Bundle.class);
        if (ingredients != null) for (Bundle item : ingredients) {
            addIngredient(new Ingredient(item.getString("name", ""), item.getString("amount", "")));
        }
        List<Bundle> steps = BundleCompat.getParcelableArrayList(state, "steps", Bundle.class);
        if (steps != null) for (Bundle item : steps) {
            String body = item.getString("body", "");
            addStep(item.containsKey("id") ? new RecipeStep(item.getString("id"), stepRows.size() + 1,
                    item.getString("title", ""), body, item.getString("imageUrl", "")) : null);
            View row = stepRows.get(stepRows.size() - 1);
            ((TextView) row.findViewById(R.id.step_body)).setText(body);
            String photo = item.getString("photo", "");
            if (!photo.isEmpty()) setStepPhoto(row, Uri.parse(photo));
        }
        int pending = state.getInt("pendingStep", -1);
        if (pending >= 0 && pending < stepRows.size()) pendingStep = stepRows.get(pending);
        setPublishing(false);
    }

    private void rememberOriginal(String url) {
        originalImages.add(url);
        storage.rememberImage(url);
    }

    private void showCover(Object source) {
        binding.photoPrompt.setVisibility(View.GONE);
        binding.photoPreview.setVisibility(View.VISIBLE);
        Glide.with(this).load(source).centerCrop().into(binding.photoPreview);
    }

    private void setStepPhoto(View row, Uri uri) {
        stepImages.put(row, uri);
        ImageView preview = row.findViewById(R.id.step_image_preview);
        preview.setVisibility(View.VISIBLE);
        Glide.with(this).load(uri).centerCrop().into(preview);
        updatePhotoControls(row, true);
    }

    private void addIngredient() {
        if (ingredientRows.size() >= 50) { showError(getString(R.string.msg_max_ingredients)); return; }
        addIngredient(null);
    }

    private void addIngredient(Ingredient ingredient) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_ingredient_editor, binding.ingredientsContainer, false);
        ingredientRows.add(row); binding.ingredientsContainer.addView(row);
        if (ingredient != null) {
            ((TextView) row.findViewById(R.id.ingredient_name)).setText(ingredient.name);
            ((TextView) row.findViewById(R.id.ingredient_amount)).setText(
                    (ingredient.amount == null ? "" : ingredient.amount)
                            + (ingredient.unit == null ? "" : ingredient.unit));
        }
        row.findViewById(R.id.remove_ingredient).setOnClickListener(v -> {
            ingredientRows.remove(row); binding.ingredientsContainer.removeView(row);
        });
    }

    private void addStep() {
        if (stepRows.size() >= 20) { showError(getString(R.string.msg_max_steps)); return; }
        addStep(null);
    }

    private void addStep(RecipeStep step) {
        View row = LayoutInflater.from(this).inflate(R.layout.item_recipe_step_editor, binding.stepsContainer, false);
        stepRows.add(row); binding.stepsContainer.addView(row); renumberSteps();
        if (step != null) {
            row.setTag(step);
            ((TextView) row.findViewById(R.id.step_body)).setText(step.body);
            if (step.imageUrl != null && !step.imageUrl.isBlank()) {
                ImageView preview = row.findViewById(R.id.step_image_preview);
                preview.setVisibility(View.VISIBLE);
                Glide.with(this).load(step.imageUrl).centerCrop().into(preview);
            }
        }
        updatePhotoControls(row, step != null && !step.imageUrl.isBlank());
        row.findViewById(R.id.clear_step_image).setOnClickListener(v -> {
            stepImages.remove(row);
            if (step != null) step.imageUrl = "";
            ImageView photo = row.findViewById(R.id.step_image_preview);
            Glide.with(this).clear(photo);
            photo.setVisibility(View.GONE);
            updatePhotoControls(row, false);
        });
        row.findViewById(R.id.choose_step_image).setOnClickListener(v -> { pendingStep = row; stepPicker.launch("image/*"); });
        row.findViewById(R.id.remove_step).setOnClickListener(v -> {
            stepImages.remove(row); stepRows.remove(row); binding.stepsContainer.removeView(row); renumberSteps();
        });
    }

    private void updatePhotoControls(View row, boolean present) {
        row.findViewById(R.id.clear_step_image).setVisibility(present ? View.VISIBLE : View.GONE);
        ((TextView) row.findViewById(R.id.choose_step_image)).setText(present ? getString(R.string.msg_change_photo) : getString(R.string.made_it_choose_image));
    }

    private void renumberSteps() {
        for (int i = 0; i < stepRows.size(); i++)
            ((TextView) stepRows.get(i).findViewById(R.id.step_number)).setText(getString(R.string.msg_step) + " " + (i + 1));
    }

    private void publish() {
        hideError();
        var user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        String title = text(binding.titleInput);
        int servings = positiveNumber(binding.servingsInput);
        if (coverUri == null && existingCoverUrl.isBlank()) { showError(getString(R.string.msg_need_cover)); return; }
        if (title.isEmpty()) { binding.titleLayout.setError(getString(R.string.msg_need_title)); binding.titleInput.requestFocus(); return; }
        binding.titleLayout.setError(null);
        if (title.length() > 100 || servings > 100) {
            showError(getString(R.string.msg_too_long));
            return;
        }
        if (servings <= 0) { showError(getString(R.string.msg_need_servings)); return; }

        String cookingTime = binding.cookingTimeSpinner.getSelectedItem() != null ? binding.cookingTimeSpinner.getSelectedItem().toString() : "";
        if (cookingTime.contains("指定なし") || cookingTime.contains("Any")) cookingTime = "";

        String difficulty = binding.difficultySpinner.getSelectedItem() != null ? binding.difficultySpinner.getSelectedItem().toString() : "";
        if (difficulty.contains("指定なし") || difficulty.contains("Any")) difficulty = "";

        FoodPost post = new FoodPost();
        post.authorId = user.getUid(); post.title = title; post.countryCode = countryCode;
        post.servings = servings; post.story = text(binding.storyInput);
        post.tips = text(binding.tipsInput);
        post.cookingTime = cookingTime;
        post.difficulty = difficulty;
        post.localName = ""; post.pronunciation = ""; post.region = ""; post.category = "";
        if (!readRecipe(post)) return;
        if (post.story.length() > 2000 || post.steps.size() > 20 || post.ingredients.size() > 50) {
            showError(getString(R.string.msg_limits)); return;
        }
        setPublishing(true);
        publishingPost = post;
        publishingPostId = editPostId.isBlank() ? posts.createPostId() : editPostId;
        if (coverUri == null) {
            publishingPost.imageUrl = existingCoverUrl;
            uploadStepImages(user.getUid(), 0, 0);
            return;
        }
        storage.uploadPostImage(this, coverUri, user.getUid(), publishingPostId, new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String url) {
                publishingPost.imageUrl = url;
                uploadStepImages(user.getUid(), 0, 0);
            }
            @Override public void onFailure() { failPublish(getString(R.string.msg_cover_error)); }
        });
    }

    private boolean readRecipe(FoodPost post) {
        for (View row : ingredientRows) {
            String name = text(row.findViewById(R.id.ingredient_name));
            String amount = text(row.findViewById(R.id.ingredient_amount));
            if (name.length() > 100 || amount.length() > 100) { showError(getString(R.string.msg_ingredient_limit)); return false; }
            if (name.isEmpty() != amount.isEmpty()) {
                showError(getString(R.string.msg_ingredient_required));
                return false;
            }
            if (!name.isEmpty()) post.ingredients.add(new Ingredient(UUID.randomUUID().toString(), name, amount, "", "", false));
        }
        for (int i = 0; i < stepRows.size(); i++) {
            String body = text(stepRows.get(i).findViewById(R.id.step_body));
            RecipeStep original = (RecipeStep) stepRows.get(i).getTag();
            if (body.isEmpty() && (stepImages.containsKey(stepRows.get(i))
                    || original != null && !original.imageUrl.isBlank())) {
                showError(getString(R.string.msg_need_step));
                return false;
            }
            if (body.length() > 1000) { showError(getString(R.string.msg_step_limit)); return false; }
            if (!body.isEmpty()) {
                post.steps.add(new RecipeStep(original == null ? UUID.randomUUID().toString() : original.id,
                        post.steps.size() + 1, original == null ? "" : original.title, body,
                        original == null ? "" : original.imageUrl));
            }
        }
        if (post.ingredients.isEmpty() || post.steps.isEmpty()) {
            showError(getString(R.string.msg_recipe_required));
            return false;
        }
        return true;
    }

    private void uploadStepImages(String uid, int rowIndex, int postStepIndex) {
        if (isDestroyed() || isFinishing()) { failPublish(""); return; }
        if (publishingPost.steps.isEmpty() || rowIndex >= stepRows.size()) { savePost(); return; }
        View row = stepRows.get(rowIndex);
        String body = text(row.findViewById(R.id.step_body));
        if (body.isEmpty()) { uploadStepImages(uid, rowIndex + 1, postStepIndex); return; }
        Uri uri = stepImages.get(row);
        if (uri == null) { uploadStepImages(uid, rowIndex + 1, postStepIndex + 1); return; }
        storage.uploadStepImage(this, uri, uid, publishingPostId, new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String url) { publishingPost.steps.get(postStepIndex).imageUrl = url; uploadStepImages(uid, rowIndex + 1, postStepIndex + 1); }
            @Override public void onFailure() { failPublish(getString(R.string.msg_upload_error)); }
        });
    }

    private void savePost() {
        PostRepository.Completion completion = successful -> {
            if (!successful) { failPublish(getString(R.string.msg_save_error)); return; }
            PostRepository.markChanged();
            java.util.List<String> retained = new java.util.ArrayList<>();
            retained.add(publishingPost.imageUrl);
            for (RecipeStep step : publishingPost.steps) retained.add(step.imageUrl);
            storage.finishUpload(publishingPost.authorId, publishingPostId, true, retained);
            if (isDestroyed() || isFinishing()) return;
            Toast.makeText(this, editPostId.isBlank() ? getString(R.string.msg_published) : getString(R.string.msg_updated),
                    Toast.LENGTH_SHORT).show();
            finish();
        };
        if (editPostId.isBlank()) posts.publish(publishingPostId, publishingPost, completion);
        else posts.update(publishingPostId, publishingPost, completion);
    }


    @SuppressWarnings("unchecked")
    private void loadPostForEditing() {
        setPublishing(true);
        posts.loadPost(editPostId, new PostRepository.DetailCallback() {
            @Override public void onSuccess(FoodPostDetail post) {
                var user = FirebaseAuth.getInstance().getCurrentUser();
                if (user == null || !user.getUid().equals(post.authorId)) {
                    Toast.makeText(CreatePostActivity.this, R.string.edit_post_not_allowed, Toast.LENGTH_LONG).show();
                    finish();
                    return;
                }
                if (isDestroyed() || isFinishing()) return;
                binding.titleInput.setText(post.title);
                binding.storyInput.setText(post.story);
                binding.tipsInput.setText(post.tips);
                binding.servingsInput.setText(String.valueOf(post.servings));

                if (post.cookingTime != null && !post.cookingTime.isEmpty()) {
                    ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.cookingTimeSpinner.getAdapter();
                    if (adapter != null) {
                        int pos = adapter.getPosition(post.cookingTime);
                        if (pos >= 0) binding.cookingTimeSpinner.setSelection(pos);
                    }
                }

                if (post.difficulty != null && !post.difficulty.isEmpty()) {
                    ArrayAdapter<CharSequence> adapter = (ArrayAdapter<CharSequence>) binding.difficultySpinner.getAdapter();
                    if (adapter != null) {
                        int pos = adapter.getPosition(post.difficulty);
                        if (pos >= 0) binding.difficultySpinner.setSelection(pos);
                    }
                }

                countryCode = post.countryCodes.isEmpty() ? "" : post.countryCodes.get(0);
                CountryPickerActivity.display(binding.countrySelect, countryCode);
                cookingTime = post.cookingTime;
                difficulty = post.difficulty;
                showTags();
                existingCoverUrl = post.imageUrl;
                rememberOriginal(post.imageUrl);
                for (RecipeStep step : post.steps) rememberOriginal(step.imageUrl);
                if (!existingCoverUrl.isBlank()) showCover(existingCoverUrl);
                for (Ingredient ingredient : post.ingredients) addIngredient(ingredient);
                for (RecipeStep step : post.steps) addStep(step);
                if (ingredientRows.isEmpty()) addIngredient();
                if (stepRows.isEmpty()) addStep();
                editLoaded = true;
                setPublishing(false);
                binding.publishButton.setEnabled(true);
            }
            @Override public void onNotFound() { showLoadFailure(); }
            @Override public void onFailure() { showLoadFailure(); }
        });
    }

    private void showLoadFailure() {
        Toast.makeText(this, R.string.edit_post_load_failed, Toast.LENGTH_LONG).show();
        finish();
    }

    private void failPublish(String message) {
        storage.finishUpload(publishingPost.authorId, publishingPostId, false, List.of());
        if (!isDestroyed() && !isFinishing()) { setPublishing(false); showError(message); }
    }
    private void setPublishing(boolean value) {
        // Rotating mid-upload would discard the photos or allow a second submission.
        setRequestedOrientation(value ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        if (value) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        binding.publishButton.setEnabled(!value);
        binding.publishButton.setText(value ? getString(R.string.msg_busy) : editPostId.isBlank() ? getString(R.string.ui_publish) : getString(R.string.save_profile));
    }
    private void hideError() { binding.errorText.setVisibility(View.GONE); }
    private void showError(String message) {
        binding.errorText.setText(message);
        binding.errorText.setVisibility(View.VISIBLE);
        binding.errorText.post(() -> binding.errorText.requestRectangleOnScreen(
                new android.graphics.Rect(0, 0, binding.errorText.getWidth(), binding.errorText.getHeight())));
    }
    private int positiveNumber(EditText input) { try { return Integer.parseInt(text(input)); } catch (NumberFormatException ignored) { return 0; } }
    private String text(TextView view) { return view.getText() == null ? "" : view.getText().toString().trim(); }

    @Override protected void onDestroy() { storage.shutdown(); super.onDestroy(); }
}