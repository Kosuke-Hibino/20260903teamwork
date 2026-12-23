package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.Query;
import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;

import java.util.ArrayList;
import java.util.List;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPost;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostDetail;
import jp.ac.meijou.android.a20260903teamwork.model.Ingredient;
import jp.ac.meijou.android.a20260903teamwork.model.IngredientSubstitution;
import jp.ac.meijou.android.a20260903teamwork.model.RecipeStep;

public class PostRepository {
    private static final int PAGE_SIZE = 20;
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public String createPostId() {
        return firestore.collection("posts").document().getId();
    }

    public void publish(String postId, FoodPost post, Completion completion) {
        java.util.Map<String, Object> values = post.toMap();
        values.put("status", "published");

        firestore.collection("posts").document(postId).set(values)
                .addOnCompleteListener(task -> completion.onComplete(task.isSuccessful()));
    }

    public void update(String postId, FoodPost post, Completion completion) {
        firestore.collection("posts").document(postId).update(post.toUpdateMap())
                .addOnCompleteListener(task -> completion.onComplete(task.isSuccessful()));
    }

    public void loadPublishedPage(String country, DocumentSnapshot after, PageCallback callback) {
        Query query = firestore.collection("posts")
                .whereEqualTo("schemaVersion", FoodPost.SCHEMA_VERSION)
                .whereEqualTo("status", "published")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PAGE_SIZE);
        if (!country.isEmpty()) query = query.whereArrayContains("countryCodes", country);
        if (after != null) query = query.startAfter(after);
        query.get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailure();
                return;
            }
            List<DocumentSnapshot> documents = task.getResult().getDocuments();
            List<FoodPostSummary> posts = new ArrayList<>();
            for (DocumentSnapshot document : documents) {
                posts.add(toSummary(document));
            }
            DocumentSnapshot last = documents.isEmpty() ? null : documents.get(documents.size() - 1);
            callback.onSuccess(posts, last, documents.size() == PAGE_SIZE);
        });
    }

    public void loadPost(String postId, DetailCallback callback) {
        firestore.collection("posts").document(postId).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailure();
            } else if (!task.getResult().exists()) {
                callback.onNotFound();
            } else {
                callback.onSuccess(toDetail(task.getResult()));
            }
        });
    }

    public void deletePost(String postId, Completion completion) {
        firestore.collection("posts").document(postId).delete().addOnCompleteListener(done -> {
            if (done.isSuccessful()) markChanged();
            completion.onComplete(done.isSuccessful());
        });
    }

    private static long revision;
    public static long revision() { return revision; }
    public static void markChanged() { revision++; }

    public void loadSummaries(List<String> postIds, SummariesCallback callback) {
        if (postIds.isEmpty()) {
            callback.onSuccess(new ArrayList<>(), new ArrayList<>());
            return;
        }
        List<Task<DocumentSnapshot>> tasks = new ArrayList<>();
        for (String postId : postIds) {
            tasks.add(firestore.collection("posts").document(postId).get());
        }
        Tasks.whenAllComplete(tasks).addOnCompleteListener(completed -> {
            List<FoodPostSummary> posts = new ArrayList<>();
            List<String> missingPostIds = new ArrayList<>();
            for (int index = 0; index < tasks.size(); index++) {
                Task<DocumentSnapshot> task = tasks.get(index);
                if (!task.isSuccessful()) {
                    callback.onFailure();
                    return;
                }
                DocumentSnapshot document = task.getResult();
                if (document == null || !document.exists()
                        || !"published".equals(document.getString("status"))
                        || !"public".equals(document.getString("visibility"))) {
                    missingPostIds.add(postIds.get(index));
                } else {
                    posts.add(toSummary(document));
                }
            }
            callback.onSuccess(posts, missingPostIds);
        });
    }

    public void loadByAuthor(String authorId, DocumentSnapshot after, PageCallback callback) {
        Query query = firestore.collection("posts").whereEqualTo("authorId", authorId)
                .whereEqualTo("schemaVersion", FoodPost.SCHEMA_VERSION)
                .whereEqualTo("status", "published")
                .whereEqualTo("visibility", "public")
                .orderBy("createdAt", Query.Direction.DESCENDING).limit(PAGE_SIZE);
        if (after != null) query = query.startAfter(after);
        query.get()
                .addOnCompleteListener(task -> {
                    if (!task.isSuccessful()) {
                        callback.onFailure();
                        return;
                    }
                    List<FoodPostSummary> posts = new ArrayList<>();
                    for (DocumentSnapshot document : task.getResult().getDocuments()) posts.add(toSummary(document));
                    var docs = task.getResult().getDocuments();
                    callback.onSuccess(posts, docs.isEmpty() ? null : docs.get(docs.size()-1), docs.size() == PAGE_SIZE);
                });
    }

    private FoodPostDetail toDetail(DocumentSnapshot document) {
        FoodPostDetail post = new FoodPostDetail();
        String rawTips = value(document.getString("tips"));
        post.tips = extractTipsAndMeta(rawTips, post);
        post.id = document.getId();
        post.authorId = value(document.getString("authorId"));
        post.title = value(document.getString("title"));
        post.localName = value(document.getString("localName"));
        post.pronunciation = value(document.getString("pronunciation"));
        post.region = value(document.getString("region"));
        post.category = value(document.getString("category"));
        post.story = value(document.getString("story"));
        post.eatingOccasion = value(document.getString("eatingOccasion"));
        post.learnedFrom = value(document.getString("learnedFrom"));
        post.regionalFeature = value(document.getString("regionalFeature"));
        post.schemaVersion = intValue(document.get("schemaVersion"), 0);
        post.servings = intValue(document.get("servings"), 0);
        post.visibility = value(document.getString("visibility"));
        post.status = value(document.getString("status"));
        post.completedStep = intValue(document.get("completedStep"), 0);
        addStrings(document.get("equipment"), post.equipment);
        addStrings(document.get("countryCodes"), post.countryCodes);
        addStrings(document.get("mealOccasions"), post.mealOccasions);
        Object images = document.get("imageUrls");
        if (images instanceof List<?> && !((List<?>) images).isEmpty()
                && ((List<?>) images).get(0) instanceof String) {
            post.imageUrl = StorageRepository.displayUrl((String) ((List<?>) images).get(0));
        }
        Object ingredients = document.get("ingredients");
        if (ingredients instanceof List<?>) {
            for (Object item : (List<?>) ingredients) {
                if (!(item instanceof java.util.Map<?, ?>)) continue;
                java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
                post.ingredients.add(new Ingredient(stringValue(map.get("id")), stringValue(map.get("name")),
                        stringValue(map.get("amount")), stringValue(map.get("unit")),
                        stringValue(map.get("note")), Boolean.TRUE.equals(map.get("optional"))));
            }
        }
        Object steps = document.get("steps");
        if (steps instanceof List<?>) {
            for (Object item : (List<?>) steps) {
                if (!(item instanceof java.util.Map<?, ?>)) continue;
                java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
                Object order = map.get("order");
                int number = order instanceof Number ? ((Number) order).intValue() : post.steps.size() + 1;
                post.steps.add(new RecipeStep(stringValue(map.get("id")), number,
                        stringValue(map.get("title")), stringValue(map.get("body")),
                        StorageRepository.displayUrl(stringValue(map.get("imageUrl")))));
            }
        }
        Object substitutions = document.get("substitutions");
        if (substitutions instanceof List<?>) {
            for (Object item : (List<?>) substitutions) {
                if (!(item instanceof java.util.Map<?, ?>)) continue;
                java.util.Map<?, ?> map = (java.util.Map<?, ?>) item;
                post.substitutions.add(new IngredientSubstitution(
                        stringValue(map.get("originalIngredient")),
                        stringValue(map.get("substituteIngredient")),
                        stringValue(map.get("amountGuide")),
                        stringValue(map.get("difference")),
                        stringValue(map.get("note")),
                        stringList(map.get("availableCountryCodes"))));
            }
        }
        return post;
    }

    private String extractTipsAndMeta(String rawTips, FoodPostDetail post) {
        if (rawTips == null || rawTips.isEmpty()) return "";
        String result = rawTips;
        if (result.contains("[CookTime:")) {
            int start = result.indexOf("[CookTime:");
            int end = result.indexOf("]", start);
            if (end > start) {
                post.cookingTime = result.substring(start + 10, end);
                result = result.substring(0, start) + result.substring(end + 1);
            }
        }
        if (result.contains("[Diff:")) {
            int start = result.indexOf("[Diff:");
            int end = result.indexOf("]", start);
            if (end > start) {
                post.difficulty = result.substring(start + 6, end);
                result = result.substring(0, start) + result.substring(end + 1);
            }
        }
        return result.trim();
    }

    private String extractTipsAndMetaSummary(String rawTips, FoodPostSummary post) {
        if (rawTips == null || rawTips.isEmpty()) return "";
        String result = rawTips;
        if (result.contains("[CookTime:")) {
            int start = result.indexOf("[CookTime:");
            int end = result.indexOf("]", start);
            if (end > start) {
                post.cookingTime = result.substring(start + 10, end);
                result = result.substring(0, start) + result.substring(end + 1);
            }
        }
        if (result.contains("[Diff:")) {
            int start = result.indexOf("[Diff:");
            int end = result.indexOf("]", start);
            if (end > start) {
                post.difficulty = result.substring(start + 6, end);
                result = result.substring(0, start) + result.substring(end + 1);
            }
        }
        return result.trim();
    }

    private void addStrings(Object source, List<String> destination) {
        if (!(source instanceof List<?>)) return;
        for (Object value : (List<?>) source) if (value instanceof String) destination.add((String) value);
    }

    private String stringValue(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private int intValue(Object value, int fallback) {
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private List<String> stringList(Object source) {
        List<String> result = new ArrayList<>();
        addStrings(source, result);
        return result;
    }

    private FoodPostSummary toSummary(DocumentSnapshot document) {
        FoodPostSummary post = new FoodPostSummary();
        post.id = document.getId();
        post.authorId = value(document.getString("authorId"));
        post.title = value(document.getString("title"));
        post.localName = value(document.getString("localName"));
        post.category = value(document.getString("category"));
        post.region = value(document.getString("region"));
        post.story = value(document.getString("story"));
        extractTipsAndMetaSummary(value(document.getString("tips")), post);
        post.hasRecipe = Boolean.TRUE.equals(document.getBoolean("hasRecipe"));
        post.servings = intValue(document.get("servings"), 2);
        Object countries = document.get("countryCodes");
        if (countries instanceof List<?>) {
            for (Object code : (List<?>) countries) if (code instanceof String) post.countryCodes.add((String) code);
        }
        addStrings(document.get("mealOccasions"), post.mealOccasions);
        Object ingredientValues = document.get("ingredients");
        if (ingredientValues instanceof List<?>) {
            for (Object item : (List<?>) ingredientValues) {
                if (item instanceof java.util.Map<?, ?>) {
                    String name = stringValue(((java.util.Map<?, ?>) item).get("name"));
                    if (!name.isBlank()) post.ingredientNames.add(name);
                }
            }
        }
        Object images = document.get("imageUrls");
        if (images instanceof List<?> && !((List<?>) images).isEmpty()) {
            Object first = ((List<?>) images).get(0);
            if (first instanceof String) post.imageUrl = StorageRepository.displayUrl((String) first);
        }
        Object substitutions = document.get("substitutions");
        post.hasSubstitutions = substitutions instanceof List<?> && !((List<?>) substitutions).isEmpty();
        return post;
    }

    private String value(String value) {
        return value == null ? "" : value;
    }

    public interface Completion {
        void onComplete(boolean successful);
    }

    public interface PageCallback {
        void onSuccess(List<FoodPostSummary> posts, DocumentSnapshot lastDocument, boolean hasMore);
        void onFailure();
    }

    public interface DetailCallback {
        void onSuccess(FoodPostDetail post);
        void onNotFound();
        void onFailure();
    }

    public interface SummariesCallback {
        void onSuccess(List<FoodPostSummary> posts, List<String> missingPostIds);
        void onFailure();
    }

    public interface AuthorPostsCallback {
        void onSuccess(List<FoodPostSummary> posts);
        void onFailure();
    }
}