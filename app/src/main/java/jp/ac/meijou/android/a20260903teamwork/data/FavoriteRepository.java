package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FavoriteRepository {
    private static final int PAGE_SIZE = 20;
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public void isFavorite(String uid, String postId, StatusCallback callback) {
        firestore.collection("favorites").document(uid).collection("items").document(postId)
                .get().addOnCompleteListener(task -> {
                    if (task.isSuccessful()) callback.onLoaded(task.getResult().exists());
                    else callback.onFailure();
                });
    }

    public void setFavorite(String uid, String postId, boolean favorite, Completion callback) {
        var reference = firestore.collection("favorites").document(uid)
                .collection("items").document(postId);
        if (favorite) {
            Map<String, Object> value = new HashMap<>();
            value.put("postId", postId);
            value.put("createdAt", FieldValue.serverTimestamp());
            reference.set(value).addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
        } else {
            reference.delete().addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
        }
    }

    public void loadPage(String uid, DocumentSnapshot after, PageCallback callback) {
        Query query = firestore.collection("favorites").document(uid).collection("items")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(PAGE_SIZE);
        if (after != null) query = query.startAfter(after);
        query.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailure();
                return;
            }
            List<DocumentSnapshot> documents = task.getResult().getDocuments();
            List<String> postIds = new ArrayList<>();
            for (DocumentSnapshot document : documents) {
                String postId = document.getString("postId");
                postIds.add(postId == null || postId.isBlank() ? document.getId() : postId);
            }
            DocumentSnapshot last = documents.isEmpty() ? null : documents.get(documents.size() - 1);
            callback.onSuccess(postIds, last, documents.size() == PAGE_SIZE);
        });
    }

    public interface StatusCallback {
        void onLoaded(boolean favorite);
        void onFailure();
    }

    public interface Completion {
        void onComplete(boolean successful);
    }

    public interface PageCallback {
        void onSuccess(List<String> postIds, DocumentSnapshot lastDocument, boolean hasMore);
        void onFailure();
    }
}
