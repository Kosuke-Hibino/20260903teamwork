package jp.ac.meijou.android.a20260903teamwork.data;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StorageRepository {
    private static final int MAX_IMAGE_SIZE = 1600;
    private static final int JPEG_QUALITY = 82;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void uploadPostImage(Context context, Uri uri, String uid, String postId,
                                UploadCallback callback) {
        executor.execute(() -> {
            try {
                byte[] bytes = compress(context, uri);
                mainHandler.post(() -> upload(bytes, uid, postId, callback));
            } catch (Exception exception) {
                mainHandler.post(callback::onFailure);
            }
        });
    }

    public void uploadProfileImage(Context context, Uri uri, String uid, UploadCallback callback) {
        executor.execute(() -> {
            try {
                byte[] bytes = compress(context, uri);
                mainHandler.post(() -> {
                    var reference = FirebaseStorage.getInstance().getReference()
                            .child("profile_images").child(uid).child("avatar.jpg");
                    StorageMetadata metadata = new StorageMetadata.Builder()
                            .setContentType("image/jpeg").build();
                    reference.putBytes(bytes, metadata).continueWithTask(task -> {
                        if (!task.isSuccessful()) throw task.getException() == null
                                ? new IllegalStateException("Upload failed") : task.getException();
                        return reference.getDownloadUrl();
                    }).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) callback.onSuccess(task.getResult().toString());
                        else callback.onFailure();
                    });
                });
            } catch (Exception exception) {
                mainHandler.post(callback::onFailure);
            }
        });
    }

    public void uploadStepImage(Context context, Uri uri, String uid, String postId,
                                int order, UploadCallback callback) {
        executor.execute(() -> {
            try {
                byte[] bytes = compress(context, uri);
                mainHandler.post(() -> {
                    var reference = FirebaseStorage.getInstance().getReference()
                            .child("post_images").child(uid).child(postId)
                            .child("step_" + order + ".jpg");
                    StorageMetadata metadata = new StorageMetadata.Builder()
                            .setContentType("image/jpeg").build();
                    reference.putBytes(bytes, metadata).continueWithTask(task -> {
                        if (!task.isSuccessful()) throw task.getException() == null
                                ? new IllegalStateException("Upload failed") : task.getException();
                        return reference.getDownloadUrl();
                    }).addOnCompleteListener(task -> {
                        if (task.isSuccessful()) callback.onSuccess(task.getResult().toString());
                        else callback.onFailure();
                    });
                });
            } catch (Exception exception) {
                mainHandler.post(callback::onFailure);
            }
        });
    }

    private void upload(byte[] bytes, String uid, String postId, UploadCallback callback) {
        var reference = FirebaseStorage.getInstance().getReference()
                .child("post_images").child(uid).child(postId).child("main.jpg");
        StorageMetadata metadata = new StorageMetadata.Builder().setContentType("image/jpeg").build();
        reference.putBytes(bytes, metadata).continueWithTask(task -> {
            if (!task.isSuccessful()) {
                throw task.getException() == null
                        ? new IllegalStateException("Upload failed") : task.getException();
            }
            return reference.getDownloadUrl();
        }).addOnCompleteListener(task -> {
            if (task.isSuccessful()) callback.onSuccess(task.getResult().toString());
            else callback.onFailure();
        });
    }

    private byte[] compress(Context context, Uri uri) throws IOException {
        BitmapFactory.Options bounds = new BitmapFactory.Options();
        bounds.inJustDecodeBounds = true;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            BitmapFactory.decodeStream(input, null, bounds);
        }
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) throw new IOException("Invalid image");

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inSampleSize = 1;
        while (bounds.outWidth / options.inSampleSize > MAX_IMAGE_SIZE * 2
                || bounds.outHeight / options.inSampleSize > MAX_IMAGE_SIZE * 2) {
            options.inSampleSize *= 2;
        }
        Bitmap bitmap;
        try (InputStream input = context.getContentResolver().openInputStream(uri)) {
            bitmap = BitmapFactory.decodeStream(input, null, options);
        }
        if (bitmap == null) throw new IOException("Unsupported image");

        float scale = Math.min(1f, (float) MAX_IMAGE_SIZE
                / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        Bitmap output = bitmap;
        if (scale < 1f) {
            output = Bitmap.createScaledBitmap(bitmap,
                    Math.round(bitmap.getWidth() * scale),
                    Math.round(bitmap.getHeight() * scale), true);
            bitmap.recycle();
        }
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        output.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, stream);
        output.recycle();
        return stream.toByteArray();
    }

    public void shutdown() {
        executor.shutdown();
    }

    public void deletePostImage(String uid, String postId) {
        FirebaseStorage.getInstance().getReference()
                .child("post_images").child(uid).child(postId).child("main.jpg")
                .delete();
    }

    public interface UploadCallback {
        void onSuccess(String downloadUrl);
        void onFailure();
    }
}
