package jp.ac.meijou.android.a20260903teamwork;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

/** Cooking time and difficulty chosen on the filter sheet. Dishes without a value never match a choice. */
final class DishFilter {
    static final DishFilter NONE = new DishFilter(0, Set.of());

    /** Longest cooking time in minutes, or 0 for any. */
    final int minutes;
    /** 1 easy, 2 medium, 3 hard. Empty for any. */
    final Set<Integer> levels;

    DishFilter(int minutes, Set<Integer> levels) {
        this.minutes = minutes;
        this.levels = java.util.Collections.unmodifiableSet(new TreeSet<>(levels));
    }

    boolean isEmpty() { return minutes == 0 && levels.isEmpty(); }

    boolean matches(FoodPostSummary post) {
        if (minutes != 0) {
            int time = minutes(post.cookingTime);
            if (time == 0 || time > minutes) return false;
        }
        return levels.isEmpty() || levels.contains(level(post.difficulty));
    }

    List<FoodPostSummary> apply(List<FoodPostSummary> posts) {
        if (isEmpty()) return posts;
        List<FoodPostSummary> results = new ArrayList<>();
        for (FoodPostSummary post : posts) if (matches(post)) results.add(post);
        return results;
    }

    /** The number in 「30分」 or "Under 5 mins", or 0 when there is none. */
    static int minutes(String saved) {
        String digits = saved == null ? "" : saved.replaceAll("\\D", "");
        return digits.isEmpty() || digits.length() > 4 ? 0 : Integer.parseInt(digits);
    }

    static int level(String saved) {
        if (saved == null) return 0;
        if (saved.contains("簡単") || saved.contains("Easy")) return 1;
        if (saved.contains("普通") || saved.contains("Medium")) return 2;
        return saved.contains("本格的") || saved.contains("Hard") ? 3 : 0;
    }

    @Override public boolean equals(Object other) {
        return other instanceof DishFilter filter && minutes == filter.minutes && levels.equals(filter.levels);
    }

    @Override public int hashCode() { return 31 * minutes + levels.hashCode(); }
}
