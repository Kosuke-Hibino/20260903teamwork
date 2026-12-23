package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.AggregateSource;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QuerySnapshot;

import java.util.Map;

public final class FollowRepository {
    public static final int PAGE_SIZE = 20;
    private final CollectionReference follows = FirebaseFirestore.getInstance().collection("follows");

    private DocumentReference relation(String source, String target) {
        return follows.document(source + "_" + target);
    }

    public Task<DocumentSnapshot> get(String source, String target) {
        return relation(source, target).get();
    }

    public Task<Void> setFollowing(String source, String target, boolean follow) {
        DocumentReference doc = relation(source, target);
        if (!follow) return doc.delete();
        return doc.set(Map.of("followerId", source, "targetUserId", target,
                "createdAt", FieldValue.serverTimestamp()));
    }

    private Query relations(String uid, boolean followers) {
        return follows.whereEqualTo(followers ? "targetUserId" : "followerId", uid);
    }

    public Task<Long> count(String uid, boolean followers) {
        return relations(uid, followers).count().get(AggregateSource.SERVER)
                .continueWith(task -> task.getResult().getCount());
    }

    public Task<QuerySnapshot> page(String uid, boolean followers, DocumentSnapshot after) {
        Query query = relations(uid, followers).limit(PAGE_SIZE);
        return (after == null ? query : query.startAfter(after)).get();
    }
}
