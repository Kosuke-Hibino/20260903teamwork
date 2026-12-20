package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class ReportRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();
    public void submit(String reporterId, String targetType, String targetId, String targetUserId,
                       String reason, String details, Completion callback) {
        String reportId = targetType + "_" + targetId;
        Map<String, Object> values = new HashMap<>();
        values.put("reporterId", reporterId); values.put("targetType", targetType);
        values.put("targetId", targetId); values.put("targetUserId", targetUserId);
        values.put("reason", reason); values.put("details", details);
        values.put("status", "open"); values.put("createdAt", FieldValue.serverTimestamp());
        firestore.collection("reports").document(reporterId).collection("items")
                .document(reportId).set(values)
                .addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }
    public interface Completion { void onComplete(boolean successful); }
}
