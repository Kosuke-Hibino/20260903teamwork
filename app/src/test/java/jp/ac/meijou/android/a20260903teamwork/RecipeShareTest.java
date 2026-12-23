package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import java.util.List;
import static org.junit.Assert.assertEquals;

public class RecipeShareTest {
    @Test public void writesTheRecipeAsPlainText() {
        assertEquals("肉じゃが\n日本\n\n【材料（2人分）】\n• じゃがいも　3個\n• 牛肉　200g"
                        + "\n\n【作り方】\n1.  切る\n2.  煮る\n\nFoodLinkより",
                RecipeShare.text("肉じゃが", "日本", "材料（2人分）", List.of("• じゃがいも　3個", "• 牛肉　200g"),
                        "作り方", List.of("1.  切る", "2.  煮る"), "FoodLinkより"));
    }

    @Test public void leavesOutMissingParts() {
        assertEquals("肉じゃが\n\nFoodLinkより",
                RecipeShare.text("肉じゃが", "", "材料", List.of(), "作り方", List.of(), "FoodLinkより"));
    }
}
