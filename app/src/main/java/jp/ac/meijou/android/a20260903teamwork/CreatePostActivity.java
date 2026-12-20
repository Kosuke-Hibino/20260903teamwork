package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import java.text.Collator;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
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
    private final List<CountryOption> countries = createCountries();
    private final PostRepository posts = new PostRepository();
    private final StorageRepository storage = new StorageRepository();
    private Uri coverUri;
    private View pendingStep;
    private String countryCode = "JP";
    private FoodPost publishingPost;
    private String publishingPostId;
    private String editPostId = "";
    private String existingCoverUrl = "";

    private final ActivityResultLauncher<String> coverPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                coverUri = uri;
                binding.photoPrompt.setVisibility(View.GONE);
                binding.photoPreview.setVisibility(View.VISIBLE);
                Glide.with(this).load(uri).centerCrop().into(binding.photoPreview);
            });
    private final ActivityResultLauncher<String> stepPicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null || pendingStep == null) return;
                stepImages.put(pendingStep, uri);
                ImageView preview = pendingStep.findViewById(R.id.step_image_preview);
                preview.setVisibility(View.VISIBLE);
                Glide.with(this).load(uri).centerCrop().into(preview);
                pendingStep = null;
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        binding = ActivityCreateFoodPostBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        binding.includeRecipe.setOnCheckedChangeListener((button, checked) ->
                binding.recipeFields.setVisibility(checked ? View.VISIBLE : View.GONE));
        binding.countrySelect.setText(countryName(countryCode));
        binding.backButton.setOnClickListener(v -> finish());
        binding.photoCard.setOnClickListener(v -> coverPicker.launch("image/*"));
        binding.countrySelect.setOnClickListener(v -> showCountryPicker());
        binding.addIngredientButton.setOnClickListener(v -> addIngredient());
        binding.addStepButton.setOnClickListener(v -> addStep());
        binding.publishButton.setOnClickListener(v -> publish());
        editPostId = getIntent().getStringExtra(EXTRA_EDIT_POST_ID);
        if (editPostId == null) editPostId = "";
        if (editPostId.isBlank()) {
            addIngredient(); addIngredient(); addStep();
        } else {
            loadPostForEditing();
        }
    }

    private void addIngredient() {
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
            if (ingredientRows.size() == 1) return;
            ingredientRows.remove(row); binding.ingredientsContainer.removeView(row);
        });
    }

    private void addStep() {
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
        row.findViewById(R.id.choose_step_image).setOnClickListener(v -> { pendingStep = row; stepPicker.launch("image/*"); });
        row.findViewById(R.id.remove_step).setOnClickListener(v -> {
            if (stepRows.size() == 1) return;
            stepImages.remove(row); stepRows.remove(row); binding.stepsContainer.removeView(row); renumberSteps();
        });
    }

    private void renumberSteps() {
        for (int i = 0; i < stepRows.size(); i++)
            ((TextView) stepRows.get(i).findViewById(R.id.step_number)).setText("作り方 " + (i + 1));
    }

    private void publish() {
        hideError();
        var user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        String title = text(binding.titleInput);
        int servings = positiveNumber(binding.servingsInput);
        int minutes = positiveNumber(binding.cookingMinutesInput);
        if (coverUri == null && existingCoverUrl.isBlank()) { showError("完成写真を選んでください。"); return; }
        if (title.isEmpty()) { binding.titleLayout.setError("料理名を入力してください。"); binding.titleInput.requestFocus(); return; }
        binding.titleLayout.setError(null);
        boolean withRecipe = binding.includeRecipe.isChecked();
        if (!withRecipe) {
            servings = 1;
            minutes = 0;
        }
        if (title.length() > 100 || servings > 100 || minutes > 10080) {
            showError("料理名は100文字、人数は100人、調理時間は10080分以内です。");
            return;
        }
        if (servings <= 0) { showError("人数を1以上の数字で入力してください。"); return; }
        if (withRecipe && !text(binding.cookingMinutesInput).isEmpty() && minutes <= 0) { showError("調理時間を1以上の数字で入力してください。"); return; }

        FoodPost post = new FoodPost();
        post.authorId = user.getUid(); post.title = title; post.countryCode = countryCode;
        post.servings = servings; post.cookingMinutes = minutes; post.story = text(binding.storyInput);
        post.localName = ""; post.pronunciation = ""; post.region = ""; post.category = "";
        int difficultyId = binding.difficultyGroup.getCheckedChipId();
        post.difficulty = difficultyId == R.id.difficulty_easy ? "easy" : difficultyId == R.id.difficulty_hard ? "hard" : "normal";
        if (withRecipe && !readRecipe(post)) return;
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
            @Override public void onFailure() { failPublish("完成写真をアップロードできませんでした。"); }
        });
    }

    private boolean readRecipe(FoodPost post) {
        for (View row : ingredientRows) {
            String name = text(row.findViewById(R.id.ingredient_name));
            String amount = text(row.findViewById(R.id.ingredient_amount));
            if (name.isEmpty() != amount.isEmpty()) {
                showError("材料名と分量を両方入力してください。");
                return false;
            }
            if (!name.isEmpty()) post.ingredients.add(new Ingredient(UUID.randomUUID().toString(), name, amount, "", "", false));
        }
        for (int i = 0; i < stepRows.size(); i++) {
            String body = text(stepRows.get(i).findViewById(R.id.step_body));
            if (!body.isEmpty()) {
                RecipeStep original = (RecipeStep) stepRows.get(i).getTag();
                post.steps.add(new RecipeStep(original == null ? UUID.randomUUID().toString() : original.id,
                        post.steps.size() + 1, original == null ? "" : original.title, body,
                        original == null ? "" : original.imageUrl, original == null ? 0 : original.timerSeconds));
            }
        }
        if (post.ingredients.isEmpty() || post.steps.isEmpty()) {
            showError("材料と作り方を1つずつ入力してください。");
            return false;
        }
        return true;
    }

    private void uploadStepImages(String uid, int rowIndex, int postStepIndex) {
        if (isDestroyed() || isFinishing()) return;
        if (publishingPost.steps.isEmpty() || rowIndex >= stepRows.size()) { savePost(); return; }
        View row = stepRows.get(rowIndex);
        String body = text(row.findViewById(R.id.step_body));
        if (body.isEmpty()) { uploadStepImages(uid, rowIndex + 1, postStepIndex); return; }
        Uri uri = stepImages.get(row);
        if (uri == null) { uploadStepImages(uid, rowIndex + 1, postStepIndex + 1); return; }
        storage.uploadStepImage(this, uri, uid, publishingPostId, postStepIndex + 1, new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String url) { publishingPost.steps.get(postStepIndex).imageUrl = url; uploadStepImages(uid, rowIndex + 1, postStepIndex + 1); }
            @Override public void onFailure() { failPublish("作り方の写真をアップロードできませんでした。"); }
        });
    }

    private void savePost() {
        PostRepository.Completion completion = successful -> {
            if (!successful) { failPublish("投稿を保存できませんでした。通信を確認してください。"); return; }
            Toast.makeText(this, editPostId.isBlank() ? "料理を公開しました" : "投稿を更新しました",
                    Toast.LENGTH_SHORT).show();
            finish();
        };
        if (editPostId.isBlank()) posts.publish(publishingPostId, publishingPost, completion);
        else posts.update(publishingPostId, publishingPost, completion);
    }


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
                binding.includeRecipe.setChecked(!post.ingredients.isEmpty() || !post.steps.isEmpty());
                binding.titleInput.setText(post.title);
                binding.storyInput.setText(post.story);
                binding.servingsInput.setText(String.valueOf(post.servings));
                binding.cookingMinutesInput.setText(post.cookingMinutes == 0 ? "" : String.valueOf(post.cookingMinutes));
                countryCode = post.countryCodes.isEmpty() ? "JP" : post.countryCodes.get(0);
                binding.countrySelect.setText(countryName(countryCode));
                int difficulty = "easy".equals(post.difficulty) ? R.id.difficulty_easy
                        : "hard".equals(post.difficulty) ? R.id.difficulty_hard : R.id.difficulty_normal;
                binding.difficultyGroup.check(difficulty);
                existingCoverUrl = post.imageUrl;
                if (!existingCoverUrl.isBlank()) {
                    binding.photoPrompt.setVisibility(View.GONE);
                    binding.photoPreview.setVisibility(View.VISIBLE);
                    Glide.with(CreatePostActivity.this).load(existingCoverUrl).centerCrop().into(binding.photoPreview);
                }
                for (Ingredient ingredient : post.ingredients) addIngredient(ingredient);
                for (RecipeStep step : post.steps) addStep(step);
                if (ingredientRows.isEmpty()) addIngredient();
                if (stepRows.isEmpty()) addStep();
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

    private void failPublish(String message) { setPublishing(false); showError(message); }
    private void setPublishing(boolean value) {
        if (value) getWindow().addFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        else getWindow().clearFlags(android.view.WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE);
        binding.publishButton.setEnabled(!value);
        binding.publishButton.setText(value ? "処理中…" : editPostId.isBlank() ? "この内容で公開する" : "変更を保存");
    }
    private void hideError() { binding.errorText.setVisibility(View.GONE); }
    private void showError(String message) { binding.errorText.setText(message); binding.errorText.setVisibility(View.VISIBLE); }
    private int positiveNumber(EditText input) { try { return Integer.parseInt(text(input)); } catch (NumberFormatException ignored) { return 0; } }
    private String text(TextView view) { return view.getText() == null ? "" : view.getText().toString().trim(); }

    private void showCountryPicker() {
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout content = new LinearLayout(this); content.setOrientation(LinearLayout.VERTICAL); content.setPadding(padding, 0, padding, 0);
        EditText search = new EditText(this); search.setSingleLine(true); search.setHint("国名・英語名・国コードで検索");
        content.addView(search, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ListView list = new ListView(this); content.addView(list, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, (int) (420 * getResources().getDisplayMetrics().density)));
        List<CountryOption> visible = new ArrayList<>(countries);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels(visible)); list.setAdapter(adapter);
        AlertDialog dialog = new AlertDialog.Builder(this).setTitle("料理の国・地域").setView(content).setNegativeButton("キャンセル", null).create();
        list.setOnItemClickListener((parent, view, position, id) -> { countryCode = visible.get(position).code; binding.countrySelect.setText(visible.get(position).japaneseName); dialog.dismiss(); });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim().toLowerCase(Locale.ROOT); visible.clear();
                for (CountryOption option : countries) if (option.matches(query)) visible.add(option);
                adapter.clear(); adapter.addAll(labels(visible)); adapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        }); dialog.show();
    }

    private List<String> labels(List<CountryOption> values) { List<String> result = new ArrayList<>(); for (CountryOption c : values) result.add(c.japaneseName + "  (" + c.code + ")"); return result; }
    private String countryName(String code) { for (CountryOption c : countries) if (c.code.equals(code)) return c.japaneseName; return code; }
    private static List<CountryOption> createCountries() {
        List<CountryOption> result = new ArrayList<>(); Locale japanese = Locale.JAPAN;
        Arrays.stream(Locale.getISOCountries()).forEach(code -> { Locale locale = new Locale("", code); result.add(new CountryOption(code, locale.getDisplayCountry(japanese), locale.getDisplayCountry(Locale.ENGLISH))); });
        Collator collator = Collator.getInstance(japanese); result.sort((a, b) -> collator.compare(a.japaneseName, b.japaneseName)); return result;
    }
    private static final class CountryOption {
        final String code, japaneseName, englishName;
        CountryOption(String code, String japaneseName, String englishName) { this.code = code; this.japaneseName = japaneseName; this.englishName = englishName; }
        boolean matches(String q) { return q.isEmpty() || japaneseName.contains(q) || englishName.toLowerCase(Locale.ROOT).contains(q) || code.toLowerCase(Locale.ROOT).contains(q); }
    }

    @Override protected void onDestroy() { storage.shutdown(); super.onDestroy(); }
}
