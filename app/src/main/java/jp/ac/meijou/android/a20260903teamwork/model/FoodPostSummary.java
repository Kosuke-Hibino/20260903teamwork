package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.ArrayList;
import java.util.List;

public class FoodPostSummary {
    public String id = "";
    public String authorId = "";
    public String story = "";
    public String title = "";
    public String localName = "";
    public String imageUrl = "";
    public String category = "";
    public String region = "";
    public boolean hasRecipe;
    public boolean hasSubstitutions;
    public int servings = 2;
    public int likeCount;
    public String cookingTime = "";
    public String difficulty = "";
    public List<String> countryCodes = new ArrayList<>();
    public List<String> mealOccasions = new ArrayList<>();
    public List<String> ingredientNames = new ArrayList<>();
    /** Dish name and ingredients in the app language. Filled on this device for search, never uploaded. */
    public List<String> translations = List.of();
}