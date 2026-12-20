package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.model.PostComment;

public class CommentRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public ListenerRegistration listen(String postId, CommentsCallback callback) {
        return firestore.collection("posts").document(postId).collection("comments")
                .orderBy("createdAt", Query.Direction.ASCENDING)
                .addSnapshotListener((snapshot, error) -> {
                    if (error != null || snapshot == null) {
                        callback.onFailure();
                        return;
                    }
                    List<PostComment> comments = new ArrayList<>();
                    snapshot.getDocuments().forEach(document -> {
                        PostComment comment = new PostComment();
                        comment.id = document.getId();
                        comment.authorId = value(document.getString("authorId"));
                        comment.body = value(document.getString("body"));
                        comment.createdAt = document.getTimestamp("createdAt");
                        comments.add(comment);
                    });
                    callback.onChanged(comments);
                });
    }

    public void add(String postId, String authorId, String body, AddCallback callback) {
        Map<String, Object> value = new HashMap<>();
        value.put("authorId", authorId);
        value.put("body", body);
        value.put("createdAt", FieldValue.serverTimestamp());
        value.put("updatedAt", FieldValue.serverTimestamp());
        firestore.collection("posts").document(postId).collection("comments")
                .add(value).addOnCompleteListener(task -> callback.onComplete(
                        task.isSuccessful(), task.isSuccessful() ? task.getResult().getId() : ""));
    }

    public void delete(String postId, String commentId, Completion callback) {
        firestore.collection("posts").document(postId).collection("comments")
                .document(commentId).delete()
                .addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    public void update(String postId, String commentId, String body, Completion callback) {
        Map<String, Object> value = new HashMap<>();
        value.put("body", body);
        value.put("updatedAt", FieldValue.serverTimestamp());
        firestore.collection("posts").document(postId).collection("comments")
                .document(commentId).update(value)
                .addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    public void count(String postId, CountCallback callback) {
        firestore.collection("posts").document(postId).collection("comments")
                .count().get(com.google.firebase.firestore.AggregateSource.SERVER)
                .addOnCompleteListener(task -> {
                    if (task.isSuccessful()) callback.onLoaded(task.getResult().getCount());
                    else callback.onFailure();
                });
    }

    private String value(String value) {
        return value == null ? "" : value;
    }

    public interface CommentsCallback {
        void onChanged(List<PostComment> comments);
        void onFailure();
    }

    public interface Completion {
        void onComplete(boolean successful);
    }
    public interface AddCallback { void onComplete(boolean successful, String commentId); }

    public interface CountCallback {
        void onLoaded(long count);
        void onFailure();
    }
}
