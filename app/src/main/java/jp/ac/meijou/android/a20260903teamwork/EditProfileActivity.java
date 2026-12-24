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

import com.google.android.material.textfield.TextInputLayout;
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
    private android.widget.LinearLayout[] socialRows;
    private android.widget.TextView[] socialTypes;
    private TextInputLayout[] socialInputs;
    private final SocialLink.Site[] sites = {SocialLink.Site.INSTAGRAM, SocialLink.Site.INSTAGRAM, SocialLink.Site.INSTAGRAM};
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
        socialRows = new android.widget.LinearLayout[]{binding.editSocialRow, binding.editSocial2Row, binding.editSocial3Row};
        socialTypes = new android.widget.TextView[]{binding.editSocialType, binding.editSocial2Type, binding.editSocial3Type};
        socialInputs = new TextInputLayout[]{binding.editSocialLayout, binding.editSocial2Layout, binding.editSocial3Layout};
        for (int i = 0; i < sites.length; i++) {
            int row = i;
            showSite(row, sites[row]);
            socialTypes[row].setOnClickListener(v -> chooseSite(row));
        }
        binding.addSocial.setOnClickListener(v -> {
            int next = binding.editSocial2Row.getVisibility() != View.VISIBLE ? 1 : 2;
            showSocialFields(true, next == 2);
            socialInputs[next].getEditText().requestFocus();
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
        out.putBoolean("social2", binding != null && binding.editSocial2Row.getVisibility() == View.VISIBLE);
        out.putBoolean("social3", binding != null && binding.editSocial3Row.getVisibility() == View.VISIBLE);
        for (int i = 0; i < sites.length; i++) out.putString("site" + i, sites[i].name());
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
        for (int i = 0; i < sites.length; i++) {
            showSite(i, SocialLink.Site.valueOf(state.getString("site" + i, SocialLink.Site.INSTAGRAM.name())));
        }
        loaded = true;
        setLoading(false);
    }

    private void showPhoto(Object source) {
        Glide.with(this).load(source).placeholder(R.drawable.ic_nav_profile)
                .error(R.drawable.ic_nav_profile).circleCrop().into(binding.editProfileImage);
    }

    private String siteLabel(SocialLink.Site site) {
        return site == SocialLink.Site.OTHER ? getString(R.string.profile_social_other) : site.label;
    }

    private void showSite(int row, SocialLink.Site site) {
        boolean other = site == SocialLink.Site.OTHER;
        sites[row] = site;
        socialTypes[row].setText(siteLabel(site));
        socialInputs[row].setError(null);
        socialInputs[row].setHint(getString(other ? R.string.profile_social_url : R.string.profile_social_name));
        socialInputs[row].setPrefixText(other ? null : "@");
    }

    private void showSocial(int row, String url) {
        if (url.isEmpty()) return;
        SocialLink link = SocialLink.parse(url);
        showSite(row, link.site());
        socialInputs[row].getEditText().setText(link.name());
    }

    private void chooseSite(int row) {
        var all = SocialLink.Site.values();
        String[] labels = new String[all.length];
        for (int i = 0; i < all.length; i++) labels[i] = siteLabel(all[i]);
        ChoiceDialog.show(this, R.string.profile_social_type, labels, sites[row].ordinal(), which -> showSite(row, all[which]));
    }

    private void showSocialFields(boolean second, boolean third) {
        if (second) binding.editSocial2Row.setVisibility(View.VISIBLE);
        if (third) {
            binding.editSocial3Row.setVisibility(View.VISIBLE);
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
                showSocial(0, profile.snsUrl);
                showSocial(1, profile.snsUrl2);
                showSocial(2, profile.snsUrl3);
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
        binding.editDisplayNameLayout.setError(null); binding.editBioLayout.setError(null);
        binding.editResidenceCountry.setError(null);
        if (name.length() > 30) { binding.editDisplayNameLayout.setError(getString(R.string.msg_name_limit)); return; }
        if (name.isBlank()) { binding.editDisplayNameLayout.setError(getString(R.string.error_display_name_required)); return; }
        if (!UserRepository.validHandle(handle)) {
            binding.editHandleLayout.setError(getString(R.string.profile_handle_hint));
            binding.editHandle.requestFocus();
            return;
        }
        for (int i = 0; i < sites.length; i++) {
            TextInputLayout field = socialInputs[i];
            field.setError(null);
            String input = text(field.getEditText());
            if (input.isEmpty()) continue;
            String link = SocialLink.url(sites[i], input);
            if (link == null || links.contains(link)) {
                field.setError(getString(link != null ? R.string.msg_duplicate : sites[i] == SocialLink.Site.OTHER
                        ? R.string.profile_social_hint : R.string.profile_social_name_error));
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
        for (var type : socialTypes) type.setEnabled(!loading);
        for (var input : socialInputs) input.getEditText().setEnabled(!loading);
        binding.addSocial.setEnabled(!loading);
        binding.saveProfileButton.setEnabled(!loading); binding.chooseProfileImageButton.setEnabled(!loading);
    }
    @Override protected void onDestroy() { storageRepository.shutdown(); super.onDestroy(); }
}
