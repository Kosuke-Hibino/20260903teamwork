package jp.ac.meijou.android.a20260903teamwork;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.HashMap;
import java.util.Map;

final class DishRatings {
    private static final int PAGE_SIZE = 20;
    private final Map<String, Task<DishOrder.Rating>> cache = new HashMap<>();

    void clear() { cache.clear(); }

    Task<DishOrder.Rating> get(String id, String cook) {
        Task<DishOrder.Rating> cached = cache.get(id);
        if (cached != null) return cached;
        Query query = FirebaseFirestore.getInstance().collection("madeItPosts")
                .whereEqualTo("publicReview", true).whereEqualTo("sourcePostId", id)
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(PAGE_SIZE);
        Task<DishOrder.Rating> task = page(query, cook, new DishOrder.Rating());
        cache.put(id, task);
        task.addOnFailureListener(error -> cache.remove(id, task));
        return task;
    }

    private Task<DishOrder.Rating> page(Query query, String cook, DishOrder.Rating rating) {
        return query.get().onSuccessTask(snapshot -> {
            for (DocumentSnapshot review : snapshot) {
                rating.add(review.get("rating"), review.get("authorId"), cook);
            }
            if (snapshot.size() < PAGE_SIZE) return Tasks.forResult(rating);
            return page(query.startAfter(snapshot.getDocuments().get(PAGE_SIZE - 1)), cook, rating);
        });
    }
}
