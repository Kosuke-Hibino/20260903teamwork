package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import static org.junit.Assert.*;

public class DishGachaTest {
    private List<FoodPostSummary> dishes(int count) {
        List<FoodPostSummary> dishes = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            FoodPostSummary dish = new FoodPostSummary();
            dish.id = "dish" + i;
            dishes.add(dish);
        }
        return dishes;
    }

    @Test public void everyDishHasTheSameChance() {
        var dishes = dishes(12);
        Random random = new Random(1);
        Map<String, Integer> counts = new HashMap<>();
        for (int i = 0; i < 12000; i++) counts.merge(DishGacha.pick(dishes, null, random).id, 1, Integer::sum);
        assertEquals(12, counts.size());
        for (int count : counts.values()) assertTrue("about 1000 each: " + counts, count > 850 && count < 1150);
    }

    @Test public void neverRepeatsThePreviousDish() {
        var dishes = dishes(3);
        Random random = new Random(1);
        String previous = null;
        for (int i = 0; i < 300; i++) {
            String next = DishGacha.pick(dishes, previous, random).id;
            assertNotEquals(previous, next);
            previous = next;
        }
    }

    @Test public void handlesOneOrNoDishes() {
        assertEquals("dish0", DishGacha.pick(dishes(1), "dish0", new Random()).id);
        assertNull(DishGacha.pick(dishes(0), null, new Random()));
    }
}
