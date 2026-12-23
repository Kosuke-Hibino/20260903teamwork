package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import static org.junit.Assert.*;

public class DishOrderTest {
    private FoodPostSummary dish(String id) {
        FoodPostSummary post = new FoodPostSummary();
        post.id = id;
        return post;
    }

    @Test public void ranksAllRatingsAndLeavesUnratedLast() {
        var empty = dish("none");
        var best = dish("best");
        var many = dish("many");
        var single = dish("single");
        var posts = new ArrayList<>(List.of(empty, single, many, best));
        var one = new DishOrder.Rating();
        one.add(5L);
        var two = new DishOrder.Rating();
        two.add(5L);
        two.add(5L);
        var all = new DishOrder.Rating();
        for (int i = 0; i < 20; i++) all.add(5L);
        all.add(1L);
        all.add(6L);
        assertEquals("★ 4.8（21件）", all.label());
        var scores = Map.of("none", new DishOrder.Rating(), "single", one, "best", two, "many", all);
        DishOrder.NEWEST.sort(posts, scores);
        assertEquals(List.of(empty, single, many, best), posts);
        DishOrder.HIGHEST.sort(posts, scores);
        assertEquals(List.of(best, single, many, empty), posts);
        DishOrder.MOST.sort(posts, scores);
        assertEquals(List.of(many, best, single, empty), posts);
    }

    @Test public void tiesKeepNewestFirst() {
        var a = dish("new");
        var b = dish("old");
        var posts = new ArrayList<>(List.of(a, b));
        var rating = new DishOrder.Rating();
        rating.add(4L);
        for (DishOrder order : DishOrder.values()) {
            order.sort(posts, Map.of("new", rating, "old", rating));
            assertEquals(List.of(a, b), posts);
        }
    }

    @Test public void ranksByLikes() {
        var none = dish("none");
        var one = dish("one"); one.likeCount = 1;
        var three = dish("three"); three.likeCount = 3;
        var posts = new ArrayList<>(List.of(none, one, three));
        DishOrder.LIKED.sort(posts, Map.of());
        assertEquals(List.of(three, one, none), posts);
    }

    @Test public void ownReviewsDoNotCount() {
        var rating = new DishOrder.Rating();
        rating.add(5L, "cook", "cook");
        rating.add(3L, "guest", "cook");
        assertEquals("★ 3.0（1件）", rating.label());
    }
}
