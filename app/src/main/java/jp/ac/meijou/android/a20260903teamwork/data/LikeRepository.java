package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/** One document per member and dish. The dish keeps the total, so lists need no extra reads. */
public class LikeRepository {
    // Totals seen on the dish screen, for lists that were loaded earlier.
    private static final Map<String, Integer> latest = new HashMap<>();
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();

    public static int count(String postId, int loaded) { return latest.getOrDefault(postId, loaded); }
    public static void remember(String postId, int count) { latest.put(postId, count); }
    static void forget(String postId) { latest.remove(postId); }

    public void isLiked(String uid, String postId, FavoriteRepository.StatusCallback callback) {
        like(uid, postId).get().addOnCompleteListener(task -> {
            if (task.isSuccessful()) callback.onLoaded(task.getResult().exists());
            else callback.onFailure();
        });
    }

    /** The rules accept the like and the new total only when they change together. */
    public void setLiked(String uid, String postId, boolean liked, FavoriteRepository.Completion callback) {
        var batch = db.batch();
        if (liked) {
            batch.set(like(uid, postId), Map.of("userId", uid, "postId", postId,
                    "createdAt", FieldValue.serverTimestamp()));
        } else batch.delete(like(uid, postId));
        batch.update(db.collection("posts").document(postId), "likeCount", FieldValue.increment(liked ? 1 : -1));
        batch.commit().addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    private DocumentReference like(String uid, String postId) {
        return db.collection("likes").document(uid + "_" + postId);
    }
}
