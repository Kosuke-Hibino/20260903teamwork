package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.*;

import java.util.List;
import java.util.Map;
import org.junit.Test;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPost;
import jp.ac.meijou.android.a20260903teamwork.model.Ingredient;
import jp.ac.meijou.android.a20260903teamwork.model.RecipeStep;

public class FoodPostTest {
    private FoodPost basicPost() {
        FoodPost post = new FoodPost();
        post.authorId = "author";
        post.title = "トマトのスープ";
        post.imageUrl = "cover.jpg";
        return post;
    }

    @Test public void coverAndTitleDoNotRequireCountryOrRecipe() {
        Map<String, Object> fields = basicPost().toMap();
        assertEquals(List.of("cover.jpg"), fields.get("imageUrls"));
        assertEquals(List.of(), fields.get("countryCodes"));
        assertEquals("", fields.get("story"));
        assertEquals("", fields.get("tips"));
        assertEquals("", fields.get("cookingTime"));
        assertEquals("", fields.get("difficulty"));
        assertEquals(false, fields.get("hasRecipe"));
        assertEquals(List.of(), fields.get("steps"));
        assertEquals(List.of(), fields.get("ingredients"));
    }

    @Test public void editingRetainsRecipeAndExcludesOwnershipAndCreationTime() {
        FoodPost post = basicPost();
        post.countryCode = "IT";
        post.tips = "生のトマトの代わりに缶詰でも作れます。";
        post.cookingTime = "30分";
        post.difficulty = "簡単 ★☆☆";
        Ingredient tomato = new Ingredient("トマト", "2個");
        RecipeStep step = new RecipeStep(1, "トマトを煮ます。");
        step.imageUrl = "step_1.jpg";
        post.ingredients.add(tomato);
        post.steps.add(step);
        Map<String, Object> fields = post.toUpdateMap();
        assertEquals(List.of("IT"), fields.get("countryCodes"));
        assertEquals(true, fields.get("hasRecipe"));
        assertEquals(List.of(tomato.toMap()), fields.get("ingredients"));
        assertEquals(List.of(step.toMap()), fields.get("steps"));
        assertEquals(post.tips, fields.get("tips"));
        assertEquals("30分", fields.get("cookingTime"));
        assertEquals("簡単 ★☆☆", fields.get("difficulty"));
        assertTrue(fields.containsKey("updatedAt"));
        for (String key : List.of("authorId", "createdAt", "status", "visibility", "schemaVersion")) {
            assertFalse(key, fields.containsKey(key));
        }
    }
}
