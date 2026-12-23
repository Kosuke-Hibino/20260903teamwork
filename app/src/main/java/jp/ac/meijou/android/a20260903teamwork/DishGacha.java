package jp.ac.meijou.android.a20260903teamwork;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

final class DishGacha {
    private DishGacha() { }

    /** Every dish has the same chance, except that the previous one is skipped when there is another. */
    static FoodPostSummary pick(List<FoodPostSummary> dishes, String previousId, Random random) {
        List<FoodPostSummary> candidates = new ArrayList<>();
        for (FoodPostSummary dish : dishes) if (!dish.id.equals(previousId)) candidates.add(dish);
        if (candidates.isEmpty()) candidates = dishes;
        return candidates.isEmpty() ? null : candidates.get(random.nextInt(candidates.size()));
    }
}
