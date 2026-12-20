package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityEditProfileBinding;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class EditProfileActivity extends AppCompatActivity {
    private static final int MAX_BIO_LENGTH = 300;
    private ActivityEditProfileBinding binding;
    private final UserRepository userRepository = new UserRepository();
    private final StorageRepository storageRepository = new StorageRepository();
    private FirebaseUser user;
    private Uri selectedImage;
    private String currentPhotoUrl = "";
    private final ActivityResultLauncher<String> imagePicker = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) { selectedImage = uri; Glide.with(this).load(uri).circleCrop().into(binding.editProfileImage); }
            });

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivityEditProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ViewCompat.setOnApplyWindowInsetsListener(binding.editProfileRoot, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom); return insets;
        });
        user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) { AuthFlowRouter.openAndClear(this, WelcomeActivity.class); return; }
        ArrayAdapter<String> countries = new ArrayAdapter<>(this, android.R.layout.simple_list_item_1, CountryNames.LABELS);
        binding.editResidenceCountry.setAdapter(countries);
        binding.editProfileBackButton.setOnClickListener(view -> finish());
        binding.chooseProfileImageButton.setOnClickListener(view -> imagePicker.launch("image/*"));
        binding.saveProfileButton.setOnClickListener(view -> save());
        load();
    }

    private void load() {
        setLoading(true);
        userRepository.loadProfile(user.getUid(), new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) {
                currentPhotoUrl = profile.photoUrl;
                binding.editDisplayName.setText(profile.displayName);
                binding.editBio.setText(profile.bio);
                binding.editResidenceCountry.setText(CountryNames.name(profile.residenceCountryCode), false);
                Glide.with(EditProfileActivity.this).load(profile.photoUrl).placeholder(R.drawable.ic_nav_profile)
                        .error(R.drawable.ic_nav_profile).circleCrop()
                        .diskCacheStrategy(DiskCacheStrategy.NONE).skipMemoryCache(true)
                        .into(binding.editProfileImage);
                setLoading(false);
            }
            @Override public void onNotFound() { setLoading(false); }
            @Override public void onFailure() { setLoading(false); Toast.makeText(EditProfileActivity.this, R.string.profile_load_failed, Toast.LENGTH_LONG).show(); }
        });
    }

    private void save() {
        String name = text(binding.editDisplayName);
        String bio = text(binding.editBio);
        String residenceCode = CountryNames.codeFor(text(binding.editResidenceCountry));
        binding.editDisplayNameLayout.setError(null); binding.editBioLayout.setError(null);
        binding.editResidenceCountryLayout.setError(null);
        if (name.isBlank()) { binding.editDisplayNameLayout.setError(getString(R.string.error_display_name_required)); return; }
        if (bio.length() > MAX_BIO_LENGTH) { binding.editBioLayout.setError(getString(R.string.error_bio_too_long)); return; }
        if (residenceCode == null) { binding.editResidenceCountryLayout.setError(getString(R.string.error_country_required)); return; }
        setLoading(true);
        if (selectedImage == null) update(name, bio, residenceCode, currentPhotoUrl);
        else storageRepository.uploadProfileImage(this, selectedImage, user.getUid(), new StorageRepository.UploadCallback() {
            @Override public void onSuccess(String url) { update(name, bio, residenceCode, url); }
            @Override public void onFailure() { setLoading(false); Toast.makeText(EditProfileActivity.this, R.string.profile_image_upload_failed, Toast.LENGTH_LONG).show(); }
        });
    }

    private void update(String name, String bio, String residence, String photo) {
        userRepository.updateProfile(user.getUid(), name, bio, null, residence, photo, successful -> {
            setLoading(false);
            if (successful) { Toast.makeText(this, R.string.profile_saved, Toast.LENGTH_SHORT).show(); finish(); }
            else Toast.makeText(this, R.string.profile_save_failed, Toast.LENGTH_LONG).show();
        });
    }

    private String text(android.widget.EditText input) { return input.getText() == null ? "" : input.getText().toString().trim(); }
    private void setLoading(boolean loading) {
        binding.editProfileLoading.setVisibility(loading ? View.VISIBLE : View.GONE);
        binding.saveProfileButton.setEnabled(!loading); binding.chooseProfileImageButton.setEnabled(!loading);
    }
    @Override protected void onDestroy() { storageRepository.shutdown(); super.onDestroy(); }
}
