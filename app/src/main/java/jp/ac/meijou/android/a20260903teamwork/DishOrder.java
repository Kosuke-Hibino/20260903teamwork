package jp.ac.meijou.android.a20260903teamwork;

import java.util.List;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

enum DishOrder {
    NEWEST, HIGHEST, MOST, LIKED;

    boolean needsRatings() { return this == HIGHEST || this == MOST; }

    static final class Rating {
        private long sum;
        private int count;

        void add(Object value) {
            if (value instanceof Long stars && stars >= 1 && stars <= 5) {
                sum += stars;
                count++;
            }
        }

        /** Reviews that cooks left on their own dish before this was blocked do not count. */
        void add(Object value, Object reviewer, String cook) {
            if (!cook.equals(reviewer)) add(value);
        }

        double average() { return count == 0 ? 0 : (double) sum / count; }

        String label() { return label(java.util.Locale.JAPAN); }

        String label(java.util.Locale locale) {
            if ("en".equals(locale.getLanguage())) {
                return count == 0 ? "☆ Not rated"
                        : String.format(java.util.Locale.ENGLISH, "★ %.1f (%d)", average(), count);
            }
            return count == 0 ? "☆ 評価なし"
                    : String.format(java.util.Locale.JAPAN, "★ %.1f（%d件）", average(), count);
        }
    }

    // Input is newest first. Stable sorting preserves that order on ties.
    void sort(List<FoodPostSummary> posts, Map<String, Rating> ratings) {
        if (this == NEWEST) return;
        if (this == LIKED) {
            posts.sort((a, b) -> Integer.compare(b.likeCount, a.likeCount));
            return;
        }
        posts.sort((a, b) -> {
            Rating left = ratings.get(a.id), right = ratings.get(b.id);
            if (this == HIGHEST) {
                int comparison = Double.compare(right.average(), left.average());
                if (comparison != 0) return comparison;
            }
            return Integer.compare(right.count, left.count);
        });
    }
}
