package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

public class BlockRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public void load(String userId, BlocksCallback callback) {
        firestore.collection("blocks").document(userId).collection("users").get()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) { callback.onFailure(); return; }
                    Set<String> ids = new HashSet<>();
                    task.getResult().getDocuments().forEach(document -> ids.add(document.getId()));
                    callback.onSuccess(ids);
                });
    }

    public void isBlocked(String userId, String targetId, StatusCallback callback) {
        firestore.collection("blocks").document(userId).collection("users").document(targetId)
                .get().addOnCompleteListener(task -> callback.onLoaded(
                        task.isSuccessful() && task.getResult().exists(), task.isSuccessful()));
    }

    public void setBlocked(String userId, String targetId, boolean blocked, Completion callback) {
        var reference = firestore.collection("blocks").document(userId).collection("users").document(targetId);
        if (blocked) {
            Map<String, Object> values = new HashMap<>(); values.put("blockedUserId", targetId);
            values.put("createdAt", FieldValue.serverTimestamp());
            reference.set(values).addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
        } else reference.delete().addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    public interface BlocksCallback { void onSuccess(Set<String> ids); void onFailure(); }
    public interface StatusCallback { void onLoaded(boolean blocked, boolean successful); }
    public interface Completion { void onComplete(boolean successful); }
}
