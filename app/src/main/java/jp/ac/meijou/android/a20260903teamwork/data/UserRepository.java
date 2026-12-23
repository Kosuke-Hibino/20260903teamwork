package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.android.gms.tasks.Task;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.net.URI;
import java.util.HashMap;
import java.util.Map;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;

public class UserRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public void loadDisplayName(String uid, DisplayNameCallback callback) {
        firestore.collection("users").document(uid).get().addOnSuccessListener(document -> {
            String name = string(document, "displayName");
            callback.onLoaded(name.isBlank() ? "FoodLinkメンバー" : name);
        }).addOnFailureListener(error -> callback.onLoaded("FoodLinkメンバー"));
    }

    public void loadProfile(String uid, ProfileCallback callback) {
        if (uid == null || uid.isBlank() || uid.contains("/")) {
            callback.onNotFound();
            return;
        }
        firestore.collection("users").document(uid).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) callback.onFailure();
            else if (!task.getResult().exists()) callback.onNotFound();
            // A device may still have a legacy profile cached from a previous login.
            else if (com.google.firebase.auth.FirebaseAuth.getInstance().getUid() == null
                    && !Boolean.TRUE.equals(task.getResult().get("publicProfile"))) callback.onFailure();
            else callback.onSuccess(fromDocument(task.getResult()));
        });
    }

    public static UserProfile fromDocument(DocumentSnapshot document) {
        UserProfile profile = new UserProfile();
        profile.uid = document.getId();
        profile.displayName = string(document, "displayName");
        profile.accountId = string(document, "accountId");
        profile.bio = string(document, "bio");
        profile.residenceCountryCode = string(document, "residenceCountryCode");
        profile.photoUrl = string(document, "photoUrl");
        if (profile.photoUrl.isBlank()) profile.photoUrl = string(document, "imageUrl");
        profile.photoUrl = StorageRepository.displayUrl(profile.photoUrl);
        String link = string(document, "snsUrl");
        if (validSocialLink(link)) profile.snsUrl = link;
        String second = string(document, "snsUrl2"), third = string(document, "snsUrl3");
        if (validSocialLink(second)) profile.snsUrl2 = second;
        if (validSocialLink(third)) profile.snsUrl3 = third;
        profile.onboardingCompleted = Boolean.TRUE.equals(document.get("onboardingCompleted"));
        return profile;
    }

    private static String string(DocumentSnapshot document, String key) {
        Object value = document.get(key);
        return value instanceof String ? (String) value : "";
    }

    public static boolean validHandle(String accountId) {
        return accountId.matches("[a-z0-9_]{3,24}");
    }

    public static boolean validSocialLink(String link) {
        if (link.isEmpty()) return true;
        if (link.length() > 300 || !link.startsWith("https://")) return false;
        try {
            URI uri = URI.create(link);
            return uri.getHost() != null && uri.getHost().contains(".")
                    && !uri.getHost().endsWith(".") && uri.getPort() <= 65535
                    && uri.getRawUserInfo() == null && !uri.getRawAuthority().endsWith(":");
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    // A false result means the requested ID is taken. A failed task means nothing was saved.
    public Task<Boolean> updateProfile(UserProfile profile) {
        var users = firestore.collection("users");
        var handles = firestore.collection("handles");
        var user = users.document(profile.uid);
        var desired = handles.document(profile.accountId);
        return firestore.runTransaction(transaction -> {
            var current = transaction.get(user);
            String previous = string(current, "accountId");
            var handle = transaction.get(desired);
            if (handle.exists() && !profile.uid.equals(handle.get("uid"))) return false;
            if (!previous.equals(profile.accountId) && validHandle(previous)) {
                var old = handles.document(previous);
                if (profile.uid.equals(transaction.get(old).get("uid"))) transaction.delete(old);
            }
            if (!handle.exists()) transaction.set(desired, Map.of("uid", profile.uid));
            Map<String, Object> fields = new HashMap<>();
            fields.put("displayName", profile.displayName);
            fields.put("accountId", profile.accountId);
            fields.put("bio", profile.bio);
            fields.put("residenceCountryCode", profile.residenceCountryCode);
            fields.put("photoUrl", profile.photoUrl);
            fields.put("snsUrl", profile.snsUrl);
            if (!profile.snsUrl2.isEmpty()) fields.put("snsUrl2", profile.snsUrl2);
            if (!profile.snsUrl3.isEmpty()) fields.put("snsUrl3", profile.snsUrl3);
            fields.put("publicProfile", true);
            fields.put("onboardingCompleted", true);
            Object created = current.get("createdAt");
            fields.put("createdAt", created == null ? FieldValue.serverTimestamp() : created);
            fields.put("updatedAt", FieldValue.serverTimestamp());
            transaction.set(user, fields);
            return true;
        });
    }

    public interface DisplayNameCallback { void onLoaded(String displayName); }

    public interface ProfileCallback {
        void onSuccess(UserProfile profile);
        void onNotFound();
        void onFailure();
    }
}
