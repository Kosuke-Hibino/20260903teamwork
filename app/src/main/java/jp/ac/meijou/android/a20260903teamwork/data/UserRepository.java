package jp.ac.meijou.android.a20260903teamwork.data;

import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.SetOptions;

import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;

public class UserRepository {
    private final FirebaseFirestore firestore = FirebaseFirestore.getInstance();

    public void loadExcludedCountries(String uid, ExclusionsCallback callback) {
        firestore.collection("users").document(uid).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailure();
                return;
            }
            List<String> result = new ArrayList<>();
            Object values = task.getResult().get("excludedCountryCodes");
            if (values instanceof List<?>) {
                for (Object value : (List<?>) values) if (value instanceof String) result.add((String) value);
            }
            callback.onSuccess(result);
        });
    }

    public void loadDisplayName(String uid, DisplayNameCallback callback) {
        firestore.collection("users").document(uid).get().addOnSuccessListener(document -> {
            String name = document.getString("displayName");
            callback.onLoaded(name == null || name.isBlank() ? "FoodLinkメンバー" : name);
        }).addOnFailureListener(error -> callback.onLoaded("FoodLinkメンバー"));
    }

    public void loadProfile(String uid, ProfileCallback callback) {
        firestore.collection("users").document(uid).get().addOnCompleteListener(task -> {
            if (!task.isSuccessful()) {
                callback.onFailure();
                return;
            }
            if (!task.getResult().exists()) {
                callback.onNotFound();
                return;
            }
            UserProfile profile = new UserProfile();
            profile.uid = uid;
            profile.displayName = value(task.getResult().getString("displayName"));
            profile.bio = value(task.getResult().getString("bio"));
            profile.homeCountryCode = value(task.getResult().getString("homeCountryCode"));
            profile.residenceCountryCode = value(task.getResult().getString("residenceCountryCode"));
            profile.photoUrl = value(task.getResult().getString("photoUrl"));
            if (profile.photoUrl.isBlank()) profile.photoUrl = value(task.getResult().getString("imageUrl"));
            addStrings(task.getResult().get("languages"), profile.languages);
            addStrings(task.getResult().get("interestedCountryCodes"), profile.interestedCountryCodes);
            addStrings(task.getResult().get("interestedFoodCultures"), profile.interestedFoodCultures);
            addStrings(task.getResult().get("excludedCountryCodes"), profile.excludedCountryCodes);
            profile.excludeHomeCountry = Boolean.TRUE.equals(task.getResult().getBoolean("excludeHomeCountry"));
            profile.onboardingCompleted = Boolean.TRUE.equals(task.getResult().getBoolean("onboardingCompleted"));
            callback.onSuccess(profile);
        });
    }

    public void updateProfile(UserProfile profile, Completion callback) {
        Map<String, Object> values = new java.util.HashMap<>();
        values.put("displayName", profile.displayName);
        values.put("bio", profile.bio);
        values.put("homeCountryCode", profile.homeCountryCode);
        values.put("residenceCountryCode", profile.residenceCountryCode);
        values.put("photoUrl", profile.photoUrl);
        values.put("languages", profile.languages);
        values.put("interestedCountryCodes", profile.interestedCountryCodes);
        values.put("interestedFoodCultures", profile.interestedFoodCultures);
        values.put("excludedCountryCodes", profile.excludedCountryCodes);
        values.put("excludeHomeCountry", profile.excludeHomeCountry);
        values.put("onboardingCompleted", profile.onboardingCompleted);
        values.put("updatedAt", FieldValue.serverTimestamp());
        firestore.collection("users").document(profile.uid).set(values, SetOptions.merge())
                .addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    private void addStrings(Object source, List<String> destination) {
        if (!(source instanceof List<?>)) return;
        for (Object item : (List<?>) source) if (item instanceof String) destination.add((String) item);
    }

    public void updateProfile(String uid, String displayName, String bio,
                              String homeCountryCode, String residenceCountryCode,
                              String photoUrl, Completion callback) {
        Map<String, Object> values = new java.util.HashMap<>();
        values.put("displayName", displayName);
        values.put("bio", bio);
        if (homeCountryCode != null) values.put("homeCountryCode", homeCountryCode);
        values.put("residenceCountryCode", residenceCountryCode);
        if (photoUrl != null) values.put("photoUrl", photoUrl);
        values.put("updatedAt", FieldValue.serverTimestamp());
        firestore.collection("users").document(uid).set(values, SetOptions.merge())
                .addOnCompleteListener(task -> callback.onComplete(task.isSuccessful()));
    }

    private String value(String source) {
        return source == null ? "" : source;
    }

    public interface ExclusionsCallback {
        void onSuccess(List<String> excludedCountryCodes);
        void onFailure();
    }

    public interface DisplayNameCallback {
        void onLoaded(String displayName);
    }

    public interface ProfileCallback {
        void onSuccess(UserProfile profile);
        void onNotFound();
        void onFailure();
    }

    public interface Completion {
        void onComplete(boolean successful);
    }
}
