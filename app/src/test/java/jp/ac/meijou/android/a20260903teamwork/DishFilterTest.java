package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import java.util.List;
import java.util.Set;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import static org.junit.Assert.*;

public class DishFilterTest {
    private FoodPostSummary dish(String time, String difficulty) {
        FoodPostSummary post = new FoodPostSummary();
        post.cookingTime = time;
        post.difficulty = difficulty;
        return post;
    }

    private final FoodPostSummary five = dish("5分以内", "簡単 ★☆☆");
    private final FoodPostSummary thirty = dish("30分", "普通 ★★☆");
    private final FoodPostSummary fortyFive = dish("45分", "本格的 ★★★");
    private final FoodPostSummary hour = dish("60分以上", "簡単 ★☆☆");
    private final FoodPostSummary unset = dish("", "");
    private final List<FoodPostSummary> all = List.of(five, thirty, fortyFive, hour, unset);

    @Test public void noChoiceKeepsEveryDish() {
        assertTrue(DishFilter.NONE.isEmpty());
        assertEquals(all, DishFilter.NONE.apply(all));
    }

    @Test public void timeIncludesTheLimitAndShorterDishes() {
        assertEquals(List.of(five), new DishFilter(15, Set.of()).apply(all));
        assertEquals(List.of(five, thirty), new DishFilter(30, Set.of()).apply(all));
        assertEquals(List.of(five, thirty, fortyFive), new DishFilter(45, Set.of()).apply(all));
    }

    @Test public void anyChosenDifficultyMatches() {
        assertEquals(List.of(five, hour), new DishFilter(0, Set.of(1)).apply(all));
        assertEquals(List.of(five, thirty, hour), new DishFilter(0, Set.of(1, 2)).apply(all));
    }

    @Test public void timeAndDifficultyMustBothMatch() {
        assertEquals(List.of(five), new DishFilter(30, Set.of(1)).apply(all));
        assertEquals(List.of(), new DishFilter(15, Set.of(3)).apply(all));
    }

    @Test public void readsEnglishAndUnexpectedValues() {
        assertEquals(List.of(1, 2, 3, 0, 0), List.of(DishFilter.level("Easy ★☆☆"), DishFilter.level("Medium"),
                DishFilter.level("Hard"), DishFilter.level("?"), DishFilter.level(null)));
        assertEquals(List.of(5, 60, 0, 0, 0), List.of(DishFilter.minutes("Under 5 mins"), DishFilter.minutes("60+ mins"),
                DishFilter.minutes("すぐ"), DishFilter.minutes(null), DishFilter.minutes("99999999999分")));
    }

    @Test public void equalChoicesAreEqual() {
        assertEquals(new DishFilter(30, Set.of(2, 1)), new DishFilter(30, Set.of(1, 2)));
        assertNotEquals(DishFilter.NONE, new DishFilter(30, Set.of()));
    }
}
