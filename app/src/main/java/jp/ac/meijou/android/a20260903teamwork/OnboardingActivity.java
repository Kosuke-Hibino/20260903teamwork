package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;

public final class OnboardingActivity extends AppCompatActivity {
    private final ProfileDraft draft = new ProfileDraft();
    private final StorageRepository storage = new StorageRepository();
    private Uri avatarUri;
    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                avatarUri = uri;
                showAvatar();
            });

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> countryPicker =
            CountryPickerActivity.register(this, code -> {
                draft.residenceCountryCode = code;
                CountryPickerActivity.display(findViewById(R.id.countrySelect), code);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (state != null) {
            draft.residenceCountryCode = state.getString("residence", draft.residenceCountryCode);
            String avatar = state.getString("avatar", "");
            if (!avatar.isEmpty()) avatarUri = Uri.parse(avatar);
        }
        showProfile();
    }
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putString("residence", draft.residenceCountryCode);
        out.putString("avatar", avatarUri == null ? "" : avatarUri.toString());
    }
    private void showAvatar() {
        ImageView image = findViewById(R.id.avatarImage);
        image.setPadding(0, 0, 0, 0);
        Glide.with(this).load(avatarUri).circleCrop().into(image);
    }
    @Override protected void onDestroy() { storage.shutdown(); super.onDestroy(); }

    private void showProfile() {
        setContentView(R.layout.activity_onboarding_profile);
        ScreenInsets.apply(this);
        configureHeader();
        EditText name = findViewById(R.id.displayNameInput);
        var user = FirebaseAuth.getInstance().getCurrentUser();
        name.setText(!TextUtils.isEmpty(draft.displayName) ? draft.displayName : user == null ? "" : user.getDisplayName());
        TextView country = findViewById(R.id.countrySelect);
        CountryPickerActivity.display(country, draft.residenceCountryCode);
        country.setOnClickListener(v -> countryPicker.launch(CountryPickerActivity.intent(
                this, CountryPickerActivity.Mode.RESIDENCE, draft.residenceCountryCode)));
        if (avatarUri != null) showAvatar();
        findViewById(R.id.photoButton).setOnClickListener(v -> imagePicker.launch("image/*"));
        findViewById(R.id.saveButton).setOnClickListener(v -> {
            String value = name.getText().toString().trim();
            if (TextUtils.isEmpty(value)) { showError(getString(R.string.error_display_name_required)); return; }
            if (value.length() > 30) { showError(getString(R.string.msg_name_limit)); return; }
            draft.displayName = value;
            save();
        });
    }

    private void configureHeader() {
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override public void handleOnBackPressed() {
                if (!findViewById(R.id.saveButton).isEnabled()) return;
                FirebaseAuth.getInstance().signOut();
                AuthFlowRouter.openAndClear(OnboardingActivity.this, MainActivity.class);
            }
        });
        findViewById(R.id.backButton).setOnClickListener(v -> getOnBackPressedDispatcher().onBackPressed());
        findViewById(R.id.skipButton).setOnClickListener(v -> skip());
    }

    private void save() {
        Button button = findViewById(R.id.saveButton); button.setEnabled(false); button.setText(getString(R.string.msg_saving));
        var user = FirebaseAuth.getInstance().getCurrentUser(); if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        Map<String, Object> data = profileData(avatarUri == null ? "" : null);
        if (avatarUri == null) { writeUser(user.getUid(), data); return; }
        storage.uploadProfileImage(this, avatarUri, user.getUid(), new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String downloadUrl) { data.put("photoUrl", downloadUrl); writeUser(user.getUid(), data); }
            @Override public void onFailure() { storage.finishUpload(user.getUid(), null, false, List.of()); button.setEnabled(true); button.setText(getString(R.string.ui_begin)); showError(getString(R.string.msg_photo_failed)); }
        });
    }

    private Map<String, Object> profileData(String photoUrl) {
        Map<String, Object> data = new HashMap<>();
        data.put("displayName", draft.displayName); data.put("bio", "");
        if (photoUrl != null) { data.put("photoUrl", photoUrl); }
        data.put("residenceCountryCode", draft.residenceCountryCode);
        data.put("onboardingCompleted", true); data.put("createdAt", FieldValue.serverTimestamp()); data.put("updatedAt", FieldValue.serverTimestamp());
        return data;
    }

    private void writeUser(String uid, Map<String, Object> data) {
        findViewById(R.id.skipButton).setEnabled(false);
        findViewById(R.id.saveButton).setEnabled(false);
        // Reserve the initial handle atomically. It can be changed in the profile editor.
        String handle = "cook_" + java.util.UUID.randomUUID().toString().substring(0, 8);
        data.put("accountId", handle);
        data.put("publicProfile", true);
        data.put("snsUrl", "");
        var db = FirebaseFirestore.getInstance();
        var batch = db.batch();
        batch.set(db.collection("handles").document(handle), java.util.Collections.singletonMap("uid", uid));
        batch.set(db.collection("users").document(uid), data);
        batch.commit()
                .addOnSuccessListener(ignored -> AuthFlowRouter.openAndClear(this, MainActivity.class))
                .addOnFailureListener(error -> {
                    storage.finishUpload(uid, null, false, List.of());
                    findViewById(R.id.skipButton).setEnabled(true);
                    Button button = findViewById(R.id.saveButton);
                    if (button != null) {
                        button.setEnabled(true);
                        button.setText(getString(R.string.ui_begin));
                    }
                    showError(getString(R.string.profile_save_failed));
                });
    }

    private void skip() {
        if (!findViewById(R.id.saveButton).isEnabled()) return;
        var user = FirebaseAuth.getInstance().getCurrentUser(); if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        draft.displayName = TextUtils.isEmpty(user.getDisplayName()) ? getString(R.string.foodlink_member) : user.getDisplayName();
        if (draft.displayName.length() > 30) draft.displayName = getString(R.string.foodlink_member);
        writeUser(user.getUid(), profileData(""));
    }

    private void showError(String message) { TextView error = findViewById(R.id.errorText); error.setText(message); error.setVisibility(View.VISIBLE); }
    private static final class ProfileDraft { String displayName=""; String residenceCountryCode="JP"; }
}
