package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.Source;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageException;
import com.google.firebase.storage.StorageReference;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

/** Reauthenticate before starting. Drain server pages in retryable order, then remove Auth last. */
public final class AccountDeletion {
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final StorageReference storage = FirebaseStorage.getInstance().getReference();
    private final FirebaseUser user;
    private final String uid;

    public AccountDeletion(FirebaseUser user) {
        this.user = user;
        uid = user.getUid();
    }

    public Task<Void> run() {
        var worker = Executors.newSingleThreadExecutor();
        Task<Void> task = Tasks.call(worker, () -> {
            removeRows(db.collection("favorites").document(uid).collection("items"));
            removeRows(db.collection("follows").whereEqualTo("followerId", uid));
            removeRows(db.collection("follows").whereEqualTo("targetUserId", uid));
            removeLikes();
            removePublished("madeItPosts", db.collection("madeItPosts").whereEqualTo("authorId", uid)
                    .whereEqualTo("publicReview", true).orderBy("createdAt", Query.Direction.DESCENDING));
            removePublished("posts", db.collection("posts").whereEqualTo("authorId", uid)
                    .whereEqualTo("schemaVersion", 2).whereEqualTo("status", "published")
                    .whereEqualTo("visibility", "public").orderBy("createdAt", Query.Direction.DESCENDING));
            removeProfile();
            ensureCurrentUser();
            await(user.delete());
            return null;
        });
        task.addOnCompleteListener(done -> worker.shutdown());
        return task;
    }

    private void ensureCurrentUser() {
        if (!uid.equals(FirebaseAuth.getInstance().getUid())) throw new IllegalStateException("Session changed");
    }

    private static <T> T await(Task<T> task) throws Exception {
        return Tasks.await(task, 45, TimeUnit.SECONDS);
    }

    private void removeRows(Query query) throws Exception {
        while (true) {
            ensureCurrentUser();
            var page = await(query.limit(20).get(Source.SERVER));
            if (page.isEmpty()) return;
            var batch = db.batch();
            for (var row : page) batch.delete(row.getReference());
            await(batch.commit());
        }
    }

    private void removeLikes() throws Exception {
        while (true) {
            ensureCurrentUser();
            var page = await(db.collection("likes").whereEqualTo("userId", uid).limit(20).get(Source.SERVER));
            if (page.isEmpty()) return;
            for (var row : page) {
                ensureCurrentUser();
                var post = db.collection("posts").document(row.getString("postId"));
                var batch = db.batch();
                batch.delete(row.getReference());
                if (await(post.get(Source.SERVER)).exists()) batch.update(post, "likeCount", FieldValue.increment(-1));
                await(batch.commit());
            }
        }
    }

    private void removePublished(String collection, Query query) throws Exception {
        while (true) {
            ensureCurrentUser();
            var page = await(query.limit(20).get(Source.SERVER));
            if (page.isEmpty()) return;
            for (var row : page) {
                ensureCurrentUser();
                if ("posts".equals(collection)) {
                    var folder = storage.child("post_images").child(uid).child(row.getId());
                    for (var file : await(folder.listAll()).getItems()) removeImage(file);
                } else if (!"".equals(row.getString("imageUrl"))) {
                    removeImage(storage.child("made_it_images").child(uid).child(row.getId()).child("main.jpg"));
                }
                await(row.getReference().delete());
            }
        }
    }

    private void removeImage(StorageReference image) throws Exception {
        try {
            await(image.delete());
        } catch (ExecutionException failure) {
            if (!(failure.getCause() instanceof StorageException error)
                    || error.getErrorCode() != StorageException.ERROR_OBJECT_NOT_FOUND) throw failure;
        }
    }

    private void removeProfile() throws Exception {
        ensureCurrentUser();
        DocumentReference profile = db.collection("users").document(uid);
        var data = await(profile.get(Source.SERVER));
        if (!data.exists()) return;
        String photo = data.getString("photoUrl");
        if (photo != null && !photo.isBlank()) {
            var folder = storage.child("profile_images").child(uid);
            removeImage(folder.child("avatar.jpg"));
            removeImage(folder.child("avatar_alt.jpg"));
        }
        var batch = db.batch();
        String handle = data.getString("accountId");
        if (handle != null && UserRepository.validHandle(handle)) {
            var ref = db.collection("handles").document(handle);
            if (uid.equals(await(ref.get(Source.SERVER)).getString("uid"))) batch.delete(ref);
        }
        batch.delete(profile);
        await(batch.commit());
    }
}
