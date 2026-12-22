package jp.ac.meijou.android.a20260903teamwork;

import java.util.Locale;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityEditProfileBinding;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;

public class EditProfileActivity extends AppCompatActivity {
    private static final int MAX_BIO_LENGTH = 300;
    private ActivityEditProfileBinding binding;
    private final UserRepository userRepository = new UserRepository();
    private final StorageRepository storageRepository = new StorageRepository();
    private FirebaseUser user;
    private Uri selectedImage;
    private String residenceCode = "";
    private String currentPhotoUrl = "";
    private boolean loaded;
    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) { selectedImage = uri; showPhoto(uri); }
            });

    private final androidx.activity.result.ActivityResultLauncher<android.content.Intent> countryPicker =
            CountryPickerActivity.register(this, code -> {
                residenceCode = code;
                binding.editResidenceCountry.setError(null);
                CountryPickerActivity.display(binding.editResidenceCountry, code);
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { AuthFlowRouter.openAndClear(this, MainActivity.class); return; }
        binding.editResidenceCountry.setOnClickListener(v -> countryPicker.launch(
                CountryPickerActivity.intent(this, CountryPickerActivity.Mode.RESIDENCE, residenceCode)));
        binding.editProfileBackButton.setOnClickListener(view -> finish());
        binding.chooseProfileImageButton.setOnClickListener(view -> imagePicker.launch("image/*"));
        binding.addSocial.setOnClickListener(v -> {
            if (binding.editSocial2Layout.getVisibility() != android.view.View.VISIBLE) {
                binding.editSocial2Layout.setVisibility(android.view.View.VISIBLE);
                binding.editSocial2.requestFocus();
            } else {
                binding.editSocial3Layout.setVisibility(android.view.View.VISIBLE);
                binding.addSocial.setVisibility(android.view.View.GONE);
                binding.editSocial3.requestFocus();
            }
        });
        binding.saveProfileButton.setOnClickListener(view -> save());
        if (state != null && state.getBoolean("loaded")) restoreForm(state);
        else load();
    }

    // The framework restores the typed text. Reloading the profile would overwrite it.
    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putBoolean("loaded", loaded);
        out.putString("residence", residenceCode);
        out.putString("currentPhoto", currentPhotoUrl);
        out.putString("selectedImage", selectedImage == null ? "" : selectedImage.toString());
        out.putBoolean("social2", binding != null && binding.editSocial2Layout.getVisibility() == View.VISIBLE);
        out.putBoolean("social3", binding != null && binding.editSocial3Layout.getVisibility() == View.VISIBLE);
    }

    private void restoreForm(Bundle state) {
        residenceCode = state.getString("residence", "");
        CountryPickerActivity.display(binding.editResidenceCountry, residenceCode);
        currentPhotoUrl = state.getString("currentPhoto", "");
        storageRepository.rememberImage(currentPhotoUrl);
        String image = state.getString("selectedImage", "");
        if (!image.isEmpty()) selectedImage = Uri.parse(image);
        showPhoto(selectedImage == null ? currentPhotoUrl : selectedImage);
        showSocialFields(state.getBoolean("social2"), state.getBoolean("social3"));
        loaded = true;
        setLoading(false);
    }

    private void showPhoto(Object source) {
        Glide.with(this).load(source).placeholder(R.drawable.ic_nav_profile)
                .error(R.drawable.ic_nav_profile).circleCrop().into(binding.editProfileImage);
    }

    private void showSocialFields(boolean second, boolean third) {
        if (second) binding.editSocial2Layout.setVisibility(View.VISIBLE);
        if (third) {
            binding.editSocial3Layout.setVisibility(View.VISIBLE);
            binding.addSocial.setVisibility(View.GONE);
        }
    }

    private void load() {
        setLoading(true);
        userRepository.loadProfile(user.getUid(), new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) {
                if (isFinishing() || isDestroyed()) return;
                currentPhotoUrl = profile.photoUrl;
                binding.editHandle.setText(profile.accountId);
                binding.editSocial.setText(profile.snsUrl);
                binding.editSocial2.setText(profile.snsUrl2);
                binding.editSocial3.setText(profile.snsUrl3);
                showSocialFields(!profile.snsUrl2.isEmpty(), !profile.snsUrl3.isEmpty());
                storageRepository.rememberImage(currentPhotoUrl);
                binding.editDisplayName.setText(profile.displayName);
                binding.editBio.setText(profile.bio);
                residenceCode = profile.residenceCountryCode;
                CountryPickerActivity.display(binding.editResidenceCountry, residenceCode);
                showPhoto(profile.photoUrl);
                loaded = true;
                setLoading(false);
            }
            @Override public void onNotFound() { loaded = true; setLoading(false); }
            @Override public void onFailure() {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(EditProfileActivity.this, R.string.profile_load_failed, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void save() {
        String name = text(binding.editDisplayName);
        String bio = text(binding.editBio);
        String handle = text(binding.editHandle).toLowerCase(Locale.ROOT);
        java.util.List<String> links = new java.util.ArrayList<>();
        binding.editHandleLayout.setError(null);
        binding.editSocialLayout.setError(null);
        binding.editDisplayNameLayout.setError(null); binding.editBioLayout.setError(null);
        binding.editResidenceCountry.setError(null);
        if (name.length() > 30) { binding.editDisplayNameLayout.setError(getString(R.string.msg_name_limit)); return; }
        if (name.isBlank()) { binding.editDisplayNameLayout.setError(getString(R.string.error_display_name_required)); return; }
        if (!UserRepository.validHandle(handle)) {
            binding.editHandleLayout.setError(getString(R.string.profile_handle_hint));
            binding.editHandle.requestFocus();
            return;
        }
        for (var field : new com.google.android.material.textfield.TextInputLayout[]{
                binding.editSocialLayout, binding.editSocial2Layout, binding.editSocial3Layout}) {
            field.setError(null);
            String link = text(field.getEditText());
            if (link.isEmpty()) continue;
            if (!UserRepository.validSocialLink(link) || links.contains(link)) {
                field.setError(links.contains(link) ? getString(R.string.msg_duplicate) : getString(R.string.profile_social_hint));
                field.getEditText().requestFocus();
                return;
            }
            links.add(link);
        }
        if (bio.length() > MAX_BIO_LENGTH) { binding.editBioLayout.setError(getString(R.string.error_bio_too_long)); return; }
        if (!CountryPickerActivity.valid(residenceCode)) { binding.editResidenceCountry.setError(getString(R.string.error_country_required)); return; }
        setLoading(true);
        UserProfile draft = new UserProfile();
        draft.uid = user.getUid();
        draft.displayName = name;
        draft.accountId = handle;
        draft.bio = bio;
        if (!links.isEmpty()) draft.snsUrl = links.get(0);
        if (links.size() > 1) draft.snsUrl2 = links.get(1);
        if (links.size() > 2) draft.snsUrl3 = links.get(2);
        draft.residenceCountryCode = residenceCode;
        draft.photoUrl = currentPhotoUrl;
        if (selectedImage == null) update(draft);
        else storageRepository.uploadProfileImage(this, selectedImage, user.getUid(), new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String url) {
                draft.photoUrl = url;
                update(draft);
            }
            @Override public void onFailure() {
                storageRepository.finishUpload(user.getUid(), null, false, java.util.List.of());
                if (isFinishing() || isDestroyed()) return;
                setLoading(false);
                Toast.makeText(EditProfileActivity.this, R.string.profile_image_upload_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void update(UserProfile draft) {
        userRepository.updateProfile(draft).addOnCompleteListener(task -> {
            boolean saved = task.isSuccessful() && Boolean.TRUE.equals(task.getResult());
            if (selectedImage != null) storageRepository.finishUpload(user.getUid(), null, saved,
                    java.util.Collections.singletonList(draft.photoUrl));
            if (isFinishing() || isDestroyed()) return;
            setLoading(false);
            if (saved) {
                Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show();
                finish();
            } else if (task.isSuccessful()) {
                binding.editHandleLayout.setError(getString(R.string.profile_handle_taken));
                binding.editHandle.requestFocus();
            } else Toast.makeText(this, R.string.profile_save_failed, Toast.LENGTH_LONG).show();
        });
    }

    private String text(android.widget.EditText input) { return input.getText() == null ? "" : input.getText().toString().trim(); }
    private void setLoading(boolean loading) {
        // Rotating mid-save would start a second screen while the first is still writing.
        setRequestedOrientation(loading ? android.content.pm.ActivityInfo.SCREEN_ORIENTATION_LOCKED
                : android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED);
        binding.editProfileLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.editDisplayName.setEnabled(!loading);
        binding.editHandle.setEnabled(!loading);
        binding.editBio.setEnabled(!loading);
        binding.editResidenceCountry.setEnabled(!loading);
        binding.editSocial.setEnabled(!loading);
        binding.editSocial2.setEnabled(!loading);
        binding.editSocial3.setEnabled(!loading);
        binding.addSocial.setEnabled(!loading);
        binding.saveProfileButton.setEnabled(!loading); binding.chooseProfileImageButton.setEnabled(!loading);
    }
    @Override protected void onDestroy() { storageRepository.shutdown(); super.onDestroy(); }
}
