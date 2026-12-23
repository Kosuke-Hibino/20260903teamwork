package jp.ac.meijou.android.a20260903teamwork.model;

import com.google.firebase.firestore.FieldValue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class FoodPost {
    public static final int SCHEMA_VERSION = 2;
    public String authorId;
    public String title;
    public String localName;
    public String pronunciation;
    public String countryCode;
    public String region;
    public String category;
    public String story = "";
    public String tips = "";
    public String eatingOccasion = "";
    public String learnedFrom = "";
    public String regionalFeature = "";
    public String imageUrl;
    public int servings = 2;
    public String cookingTime = "";
    public String difficulty = "";

    public String visibility = "public";
    public String status = "published";
    public int completedStep = 5;
    public List<String> equipment = new ArrayList<>();
    public List<String> mealOccasions = new ArrayList<>();
    public List<Ingredient> ingredients = new ArrayList<>();
    public List<RecipeStep> steps = new ArrayList<>();
    public List<IngredientSubstitution> substitutions = new ArrayList<>();

    public Map<String, Object> toMap() {
        Map<String, Object> value = new HashMap<>();
        value.put("schemaVersion", SCHEMA_VERSION);
        value.put("authorId", authorId);
        value.put("title", title);
        value.put("countryCodes", countryCode == null || countryCode.isBlank()
                ? new ArrayList<String>() : List.of(countryCode));
        value.put("story", story);
        value.put("tips", buildTipsWithMeta());
        value.put("imageUrls", imageUrl == null || imageUrl.isBlank()
                ? new ArrayList<String>() : List.of(imageUrl));
        value.put("servings", servings);
        value.put("visibility", visibility);
        value.put("hasRecipe", !ingredients.isEmpty() || !steps.isEmpty());
        value.put("ingredients", mapIngredients());
        value.put("steps", mapSteps());
        value.put("status", status);
        value.put("createdAt", FieldValue.serverTimestamp());
        value.put("updatedAt", FieldValue.serverTimestamp());
        return value;
    }

    public Map<String, Object> toUpdateMap() {
        Map<String, Object> value = toMap();
        value.keySet().retainAll(List.of("title", "countryCodes", "story", "tips", "imageUrls", "servings",
                "hasRecipe", "ingredients", "steps", "updatedAt"));
        return value;
    }

    private String buildTipsWithMeta() {
        StringBuilder builder = new StringBuilder();
        if (cookingTime != null && !cookingTime.isBlank()) {
            builder.append("[CookTime:").append(cookingTime).append("]");
        }
        if (difficulty != null && !difficulty.isBlank()) {
            builder.append("[Diff:").append(difficulty).append("]");
        }
        if (tips != null && !tips.isBlank()) {
            if (builder.length() > 0) builder.append("\n");
            builder.append(tips);
        }
        return builder.toString();
    }

    private List<Map<String, Object>> mapIngredients() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (Ingredient ingredient : ingredients) result.add(ingredient.toMap());
        return result;
    }

    private List<Map<String, Object>> mapSteps() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (RecipeStep step : steps) result.add(step.toMap());
        return result;
    }

    private List<Map<String, Object>> mapSubstitutions() {
        List<Map<String, Object>> result = new ArrayList<>();
        for (IngredientSubstitution substitution : substitutions) result.add(substitution.toMap());
        return result;
    }
}