package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.ArrayList;
import java.util.List;

public class FoodPostDetail {
    public String id = "";
    public String authorId = "";
    public String title = "";
    public String localName = "";
    public String pronunciation = "";
    public String region = "";
    public String category = "";
    public String story = "";
    public String tips = "";
    public String eatingOccasion = "";
    public String learnedFrom = "";
    public String regionalFeature = "";
    public String imageUrl = "";
    public int schemaVersion = 1;
    public int servings = 2;
    public int likeCount;
    public String cookingTime = "";
    public String difficulty = "";
    public String visibility = "public";
    public String status = "published";
    public int completedStep;
    public List<String> equipment = new ArrayList<>();
    public List<String> countryCodes = new ArrayList<>();
    public List<String> mealOccasions = new ArrayList<>();
    public List<Ingredient> ingredients = new ArrayList<>();
    public List<RecipeStep> steps = new ArrayList<>();
    public List<IngredientSubstitution> substitutions = new ArrayList<>();
}