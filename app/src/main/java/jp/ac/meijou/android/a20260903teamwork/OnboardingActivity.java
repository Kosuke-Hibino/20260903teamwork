package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ListView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AlertDialog;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.ArrayList;
import java.text.Collator;
import java.util.Arrays;
import java.util.Locale;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;

public final class OnboardingActivity extends AppCompatActivity {
    private final ProfileDraft draft = new ProfileDraft();
    private final List<CountryOption> allCountries = createCountries();
    private final StorageRepository storage = new StorageRepository();
    private Uri avatarUri;
    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                avatarUri = uri;
                ImageView image = findViewById(R.id.avatarImage);
                image.setPadding(0, 0, 0, 0);
                Glide.with(this).load(uri).circleCrop().into(image);
            });

    @Override protected void onCreate(Bundle state) { super.onCreate(state); showProfile(); }
    @Override protected void onDestroy() { storage.shutdown(); super.onDestroy(); }

    private void showProfile() {
        setContentView(R.layout.activity_onboarding_profile); configureHeader();
        EditText name = findViewById(R.id.displayNameInput);
        var user = FirebaseAuth.getInstance().getCurrentUser();
        name.setText(!TextUtils.isEmpty(draft.displayName) ? draft.displayName : user == null ? "" : user.getDisplayName());
        TextView country = findViewById(R.id.countrySelect);
        country.setText(countryName(draft.residenceCountryCode));
        country.setOnClickListener(v -> showCountryPicker(country));
        if (avatarUri != null) { ImageView image = findViewById(R.id.avatarImage); image.setPadding(0,0,0,0); Glide.with(this).load(avatarUri).circleCrop().into(image); }
        findViewById(R.id.photoButton).setOnClickListener(v -> imagePicker.launch("image/*"));
        findViewById(R.id.saveButton).setOnClickListener(v -> {
            String value = name.getText().toString().trim();
            if (TextUtils.isEmpty(value)) { showError("表示名を入力してください。"); return; }
            draft.displayName = value;
            save();
        });
    }

    private void configureHeader() {
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.skipButton).setOnClickListener(v -> skip());
    }

    private void save() {
        Button button = findViewById(R.id.saveButton); button.setEnabled(false); button.setText("保存中…");
        var user = FirebaseAuth.getInstance().getCurrentUser(); if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        Map<String, Object> data = profileData(avatarUri == null ? "" : null);
        if (avatarUri == null) { writeUser(user.getUid(), data); return; }
        storage.uploadProfileImage(this, avatarUri, user.getUid(), new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String downloadUrl) { data.put("photoUrl", downloadUrl); data.put("avatarPath", downloadUrl); writeUser(user.getUid(), data); }
            @Override public void onFailure() { button.setEnabled(true); button.setText("FoodLinkを始める"); showError("写真を保存できませんでした。もう一度お試しください。"); }
        });
    }

    private Map<String, Object> profileData(String photoUrl) {
        Map<String, Object> data = new HashMap<>();
        data.put("displayName", draft.displayName); data.put("bio", "");
        if (photoUrl != null) { data.put("photoUrl", photoUrl); data.put("avatarPath", photoUrl); }
        data.put("residenceCountryCode", draft.residenceCountryCode);
        data.put("interestedCountryCodes", List.of()); data.put("interestedCountries", List.of());
        data.put("interestedFoodCultures", List.of()); data.put("interestedCultures", List.of());
        data.put("excludedCountryCodes", List.of()); data.put("excludeHomeCountry", false);
        data.put("onboardingCompleted", true); data.put("createdAt", FieldValue.serverTimestamp()); data.put("updatedAt", FieldValue.serverTimestamp());
        return data;
    }

    private void showCountryPicker(TextView target) {
        int padding = (int) (16 * getResources().getDisplayMetrics().density);
        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(padding, 0, padding, 0);

        EditText search = new EditText(this);
        search.setSingleLine(true);
        search.setHint("国名・英語名・国コードで検索");
        content.addView(search, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        ListView list = new ListView(this);
        content.addView(list, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, (int) (420 * getResources().getDisplayMetrics().density)));

        List<CountryOption> visible = new ArrayList<>(allCountries);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, labels(visible));
        list.setAdapter(adapter);
        AlertDialog dialog = new AlertDialog.Builder(this)
                .setTitle("現在住んでいる国・地域")
                .setView(content)
                .setNegativeButton("キャンセル", null)
                .create();

        list.setOnItemClickListener((parent, view, position, id) -> {
            CountryOption selected = visible.get(position);
            draft.residenceCountryCode = selected.code;
            target.setText(selected.japaneseName);
            dialog.dismiss();
        });
        search.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {
                String query = s.toString().trim().toLowerCase(Locale.ROOT);
                visible.clear();
                for (CountryOption option : allCountries) if (option.matches(query)) visible.add(option);
                adapter.clear(); adapter.addAll(labels(visible)); adapter.notifyDataSetChanged();
            }
            @Override public void afterTextChanged(Editable s) {}
        });
        dialog.show();
    }

    private List<String> labels(List<CountryOption> countries) {
        List<String> result = new ArrayList<>();
        for (CountryOption country : countries) result.add(country.japaneseName + "  (" + country.code + ")");
        return result;
    }

    private String countryName(String code) {
        for (CountryOption country : allCountries) if (country.code.equals(code)) return country.japaneseName;
        return code;
    }

    private static List<CountryOption> createCountries() {
        Locale japanese = Locale.JAPAN;
        List<CountryOption> result = new ArrayList<>();
        Arrays.stream(Locale.getISOCountries()).forEach(code -> {
            Locale locale = new Locale("", code);
            result.add(new CountryOption(code, locale.getDisplayCountry(japanese), locale.getDisplayCountry(Locale.ENGLISH)));
        });
        Collator collator = Collator.getInstance(japanese);
        result.sort((a, b) -> collator.compare(a.japaneseName, b.japaneseName));
        return result;
    }

    private void writeUser(String uid, Map<String, Object> data) {
        FirebaseFirestore.getInstance().collection("users").document(uid).set(data)
                .addOnSuccessListener(ignored -> AuthFlowRouter.route(this, () -> {}))
                .addOnFailureListener(error -> {
                    Button button = findViewById(R.id.saveButton);
                    if (button != null) {
                        button.setEnabled(true);
                        button.setText("FoodLinkを始める");
                    }
                    showError("プロフィールを保存できませんでした。通信を確認してください。");
                });
    }

    private void skip() {
        var user = FirebaseAuth.getInstance().getCurrentUser(); if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        draft.displayName = TextUtils.isEmpty(user.getDisplayName()) ? "FoodLinkユーザー" : user.getDisplayName();
        writeUser(user.getUid(), profileData(""));
    }

    private void showError(String message) { TextView error = findViewById(R.id.errorText); error.setText(message); error.setVisibility(View.VISIBLE); }
    private static final class CountryOption {
        final String code, japaneseName, englishName;
        CountryOption(String code, String japaneseName, String englishName) { this.code = code; this.japaneseName = japaneseName; this.englishName = englishName; }
        boolean matches(String query) { return query.isEmpty() || japaneseName.contains(query) || englishName.toLowerCase(Locale.ROOT).contains(query) || code.toLowerCase(Locale.ROOT).contains(query); }
    }
    private static final class ProfileDraft { String displayName=""; String residenceCountryCode="JP"; }
}
