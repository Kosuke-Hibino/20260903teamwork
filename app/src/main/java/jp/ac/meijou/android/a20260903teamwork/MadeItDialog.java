package jp.ac.meijou.android.a20260903teamwork;

import android.app.Dialog;
import android.content.Context;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.fragment.app.DialogFragment;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;
import androidx.lifecycle.ViewModelProvider;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.DialogMadeItBinding;

public final class MadeItDialog extends DialogFragment {
    static final String RESULT = "made_it_published";
    private DialogMadeItBinding binding;
    private Composer composer;
    private final ActivityResultLauncher<String> pick = registerForActivityResult(
            new ActivityResultContracts.GetContent(), uri -> {
                if (uri == null) return;
                composer.photo = uri;
                renderPhoto();
            });

    static MadeItDialog forDish(String postId, String title) {
        Bundle args = new Bundle();
        args.putString("postId", postId);
        args.putString("title", title);
        MadeItDialog dialog = new MadeItDialog();
        dialog.setArguments(args);
        return dialog;
    }

    @NonNull @Override public Dialog onCreateDialog(Bundle state) {
        composer = new ViewModelProvider(this).get(Composer.class);
        binding = DialogMadeItBinding.inflate(android.view.LayoutInflater.from(requireContext()));
        binding.reviewDish.setText(requireArguments().getString("title"));
        binding.reviewPhotoButton.setOnClickListener(v -> {
            if (composer.photo == null) pick.launch("image/*");
            else {
                composer.photo = null;
                renderPhoto();
            }
        });
        binding.reviewRating.setOnRatingBarChangeListener((bar, stars, byUser) -> renderClear());
        binding.reviewClear.setOnClickListener(v -> binding.reviewRating.setRating(0));
        renderPhoto();
        AlertDialog dialog = new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.made_it_create)
                .setView(binding.getRoot())
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.made_it_save, null)
                .create();
        dialog.setOnShowListener(ignored -> {
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> publish());
            renderClear();
            composer.status.observe(this, status -> {
                if (binding == null) return;
                if (status == R.string.made_it_success) {
                    getParentFragmentManager().setFragmentResult(RESULT, new Bundle());
                    Toast.makeText(requireContext(), status, Toast.LENGTH_SHORT).show();
                    dismissAllowingStateLoss();
                    return;
                }
                boolean busy = status == R.string.made_it_saving;
                setCancelable(!busy);
                dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setEnabled(!busy);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setEnabled(!busy);
                dialog.getButton(AlertDialog.BUTTON_POSITIVE).setText(busy ? status : R.string.made_it_save);
                binding.reviewRating.setEnabled(!busy);
                binding.reviewClear.setEnabled(!busy);
                binding.reviewInput.setEnabled(!busy);
                binding.reviewPhotoButton.setEnabled(!busy);
                binding.reviewError.setVisibility(status == 0 || busy ? View.GONE : View.VISIBLE);
                if (status != 0 && !busy) binding.reviewError.setText(status);
            });
        });
        return dialog;
    }

    private void renderClear() {
        if (binding != null) binding.reviewClear.setVisibility(
                binding.reviewRating.getRating() > 0 ? View.VISIBLE : View.INVISIBLE);
    }

    private void renderPhoto() {
        if (binding == null) return;
        boolean selected = composer.photo != null;
        binding.reviewPhotoButton.setText(selected ? R.string.made_it_remove_image : R.string.made_it_choose_image);
        binding.reviewPreview.setVisibility(selected ? View.VISIBLE : View.GONE);
        if (selected) Glide.with(this).load(composer.photo).into(binding.reviewPreview);
        else Glide.with(this).clear(binding.reviewPreview);
    }

    private void publish() {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null) {
            GuestGate.openLogin(requireActivity());
            dismiss();
            return;
        }
        int rating = Math.round(binding.reviewRating.getRating());
        String body = binding.reviewInput.getText().toString().trim();
        if (body.isEmpty()) {
            composer.status.setValue(R.string.made_it_error_needed);
            return;
        }
        composer.upload(requireContext().getApplicationContext(), uid,
                requireArguments().getString("postId"), rating, body);
    }

    @Override public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }

    // Keep the in-flight write independent of the dialog when the phone rotates.
    public static final class Composer extends ViewModel {
        private final MutableLiveData<Integer> status = new MutableLiveData<>(0);
        private final StorageRepository storage = new StorageRepository();
        private Uri photo;

        void upload(Context app, String uid, String postId, int rating, String body) {
            if (status.getValue() == R.string.made_it_saving) return;
            status.setValue(R.string.made_it_saving);
            var document = FirebaseFirestore.getInstance().collection("madeItPosts").document();
            StorageRepository.UploadCallback callback = new StorageRepository.UploadCallback() {
                @Override public void onSuccess(String url) {
                    Map<String, Object> review = new java.util.HashMap<>(Map.of(
                            "authorId", uid, "sourcePostId", postId, "publicReview", true,
                            "body", body, "imageUrl", url, "createdAt", FieldValue.serverTimestamp()));
                    if (rating > 0) review.put("rating", rating);
                    document.set(review).addOnCompleteListener(result -> {
                        if (!result.isSuccessful() && !url.isEmpty()) {
                            storage.deleteMadeItImage(uid, document.getId());
                        }
                        if (result.isSuccessful()) jp.ac.meijou.android.a20260903teamwork.data.PostRepository.markChanged();
                        status.setValue(result.isSuccessful() ? R.string.made_it_success : R.string.made_it_error);
                    });
                }

                @Override public void onFailure() {
                    storage.deleteMadeItImage(uid, document.getId());
                    status.setValue(R.string.made_it_image_error);
                }
            };
            if (photo == null) callback.onSuccess("");
            else storage.uploadMadeItImage(app, photo, uid, document.getId(), callback);
        }

        @Override protected void onCleared() { storage.shutdown(); }
    }
}
