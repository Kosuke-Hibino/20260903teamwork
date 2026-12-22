package jp.ac.meijou.android.a20260903teamwork.data;

import android.content.Context;
import android.graphics.Bitmap;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import android.net.Uri;
import android.os.Handler;
import android.os.Looper;

import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageMetadata;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StorageRepository {
    private static final int MAX_IMAGE_SIZE = 1600;
    private static final int JPEG_QUALITY = 82;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    private final java.util.Set<String> previous = new java.util.HashSet<>();
    private final java.util.Set<String> pending = new java.util.HashSet<>();

    // Only delete files from this user's own folder. Never delete directly by a URL from Firestore.
    public static String displayUrl(String url) {
        if (url == null || url.length() > 2048) return "";
        if (url.startsWith("https://images.unsplash.com/photo-")
                || url.startsWith("https://firebasestorage.googleapis.com/v0/b/hello-world-bdbcc.firebasestorage.app/o/")) {
            return url;
        }
        return "";
    }

    private String fileName(String url) {
        if (url == null || url.isEmpty()) return "";
        try {
            return FirebaseStorage.getInstance().getReferenceFromUrl(url).getName();
        } catch (IllegalArgumentException ignored) { return ""; }
    }

    public void rememberImage(String url) {
        String file = fileName(url);
        if (!file.isEmpty()) previous.add(file);
    }

    public void uploadPostImage(Context context, Uri uri, String uid, String postId, UploadCallback callback) {
        upload(context, uri, uid, postId, previous.contains("main.jpg") ? "main_alt.jpg" : "main.jpg", callback);
    }

    public void uploadProfileImage(Context context, Uri uri, String uid, UploadCallback callback) {
        upload(context, uri, uid, null, previous.contains("avatar.jpg") ? "avatar_alt.jpg" : "avatar.jpg", callback);
    }

    public void uploadStepImage(Context context, Uri uri, String uid, String postId, UploadCallback callback) {
        // Reserve a second set of slots so a failed edit never overwrites published images.
        for (int i = 1; i <= 40; i++) {
            String name = "step_" + i + ".jpg";
            if (!previous.contains(name) && !pending.contains(name)) {
                upload(context, uri, uid, postId, name, callback);
                return;
            }
        }
        callback.onFailure();
    }

    private com.google.firebase.storage.StorageReference folder(String uid, String postId) {
        var root = FirebaseStorage.getInstance().getReference();
        return postId == null ? root.child("profile_images").child(uid)
                : root.child("post_images").child(uid).child(postId);
    }

    private com.google.firebase.storage.StorageReference madeItImage(String uid, String id) {
        return FirebaseStorage.getInstance().getReference()
                .child("made_it_images").child(uid).child(id).child("main.jpg");
    }

    public void uploadMadeItImage(Context context, Uri uri, String uid, String id, UploadCallback callback) {
        uploadImage(context, uri, madeItImage(uid, id), null, callback);
    }

    public void deleteMadeItImage(String uid, String id) {
        madeItImage(uid, id).delete().addOnFailureListener(error ->
                android.util.Log.w("Storage", "Review image cleanup incomplete"));
    }

    private void upload(Context context, Uri uri, String uid, String postId, String name, UploadCallback callback) {
        uploadImage(context, uri, folder(uid, postId).child(name), name, callback);
    }

    private void uploadImage(Context context, Uri uri, com.google.firebase.storage.StorageReference ref,
                             String name, UploadCallback callback) {
        executor.execute(() -> {
            try {
                byte[] bytes = compress(context, uri);
                mainHandler.post(() -> {
                    var metadata = new StorageMetadata.Builder().setContentType("image/jpeg").build();
                    ref.putBytes(bytes, metadata).onSuccessTask(snapshot -> {
                        if (name != null) pending.add(name);
                        return ref.getDownloadUrl();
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

    public void finishUpload(String uid, String postId, boolean success, java.util.List<String> retained) {
        var obsolete = new java.util.HashSet<>(success ? previous : pending);
        if (success) for (String url : retained) obsolete.remove(fileName(url));
        pending.clear();
        for (String file : obsolete) {
            if (!file.matches(postId == null ? "avatar(_alt)?[.]jpg" : "(main(_alt)?|step_[0-9]+)[.]jpg")) continue;
            folder(uid, postId).child(file).delete().addOnFailureListener(error ->
                    android.util.Log.w("Storage", "Image cleanup incomplete"));
        }
    }

    static byte[] compress(Context context, Uri uri) throws Exception {
        // Glide applies the camera's EXIF orientation, which JPEG re-encoding would otherwise lose.
        var glide = Glide.with(context.getApplicationContext());
        var request = glide.asBitmap().load(uri)
                .override(MAX_IMAGE_SIZE, MAX_IMAGE_SIZE).centerInside()
                .disallowHardwareConfig().skipMemoryCache(true)
                .diskCacheStrategy(DiskCacheStrategy.NONE).submit();
        try {
            Bitmap output = request.get();
            ByteArrayOutputStream stream = new ByteArrayOutputStream();
            for (int quality = JPEG_QUALITY; quality >= 32; quality -= 10) {
                stream.reset();
                if (output.compress(Bitmap.CompressFormat.JPEG, quality, stream)
                        && stream.size() <= 1024 * 1024) break;
            }
            if (stream.size() == 0 || stream.size() > 1024 * 1024) throw new IOException("Image too large");
            return stream.toByteArray();
        } finally {
            glide.clear(request);
        }
    }

    public void shutdown() {
        executor.shutdown();
    }

    public void deletePostImages(String uid, String postId, java.util.function.Consumer<Boolean> done) {
        folder(uid, postId).listAll().onSuccessTask(result -> {
            java.util.List<com.google.android.gms.tasks.Task<Void>> deletes = new java.util.ArrayList<>();
            for (var item : result.getItems()) deletes.add(item.delete());
            return com.google.android.gms.tasks.Tasks.whenAll(deletes);
        }).addOnCompleteListener(task -> done.accept(task.isSuccessful()));
    }

    public interface UploadCallback {
        void onSuccess(String downloadUrl);
        void onFailure();
    }
}
