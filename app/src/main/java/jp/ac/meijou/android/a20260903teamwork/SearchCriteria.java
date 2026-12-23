package jp.ac.meijou.android.a20260903teamwork;

import java.text.Normalizer;
import java.util.Locale;
import java.util.ArrayList;
import java.util.List;
import java.util.LinkedHashMap;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

final class SearchCriteria {
    private final String[] words;
    private final boolean recipeOnly;

    SearchCriteria(String query, boolean recipeOnly) {
        words = normalize(query).trim().split("\\s+");
        this.recipeOnly = recipeOnly;
    }

    boolean matches(FoodPostSummary post) {
        if (recipeOnly && !post.hasRecipe) return false;
        if (words.length == 1 && words[0].isEmpty()) return true;
        StringBuilder searchable = new StringBuilder(post.title).append(' ').append(post.story);
        for (String ingredient : post.ingredientNames) searchable.append(' ').append(ingredient);
        for (String translation : post.translations) searchable.append(' ').append(translation);
        for (String code : post.countryCodes) {
            searchable.append(' ').append(CountryNames.name(code)).append("料理");
            searchable.append(' ').append(new Locale("", code).getDisplayCountry(Locale.ENGLISH));
        }
        String text = normalize(searchable.toString());
        for (String word : words) if (!text.contains(word)) return false;
        return true;
    }

    static List<String> suggestions(String input, List<FoodPostSummary> posts) {
        String typed = plain(input).trim();
        String token = foldKana(typed);
        if (token.isEmpty()) return List.of();
        int last = token.lastIndexOf(' ') + 1;
        String prefix = typed.substring(0, last);
        String fragment = token.substring(last);
        Map<String, Integer> counts = new LinkedHashMap<>();
        SearchCriteria required = new SearchCriteria(prefix, true);
        for (FoodPostSummary post : posts) {
            if (!required.matches(post)) continue;
            List<String> fields = new ArrayList<>();
            fields.add(post.title);
            for (String code : post.countryCodes) fields.add(CountryNames.name(code) + "料理");
            fields.addAll(post.ingredientNames);
            fields.addAll(post.translations);
            for (String value : fields) {
                String key = normalize(value);
                if (key.contains(fragment) && !key.equals(fragment) && !key.isBlank()
                        && value.length() <= 100 - prefix.length()) {
                    counts.merge(prefix + value, 1, Integer::sum);
                }
            }
        }
        List<String> terms = new ArrayList<>(counts.keySet());
        terms.sort((a, b) -> Integer.compare(counts.get(b), counts.get(a)));
        return terms.subList(0, Math.min(5, terms.size()));
    }

    private static String normalize(String value) {
        return foldKana(plain(value));
    }

    /** Matches hiragana with katakana. The length never changes. */
    private static String foldKana(String value) {
        StringBuilder result = new StringBuilder(value);
        for (int i = 0; i < result.length(); i++) {
            char c = result.charAt(i);
            if (c >= 'ぁ' && c <= 'ゖ') result.setCharAt(i, (char) (c + 0x60));
        }
        return result.toString();
    }

    private static String plain(String value) {
        return Normalizer.normalize(value, Normalizer.Form.NFKC).toLowerCase(Locale.ROOT);
    }

    private static String userKey(String value) {
        if (value == null) return "";
        // Fold Latin accents without dropping Japanese dakuten.
        return Normalizer.normalize(normalize(value), Normalizer.Form.NFD)
                .replaceAll("[\\u0300-\\u036f]", "");
    }

    static boolean isAccountQuery(String input) {
        return normalize(input).trim().startsWith("@");
    }

    static String userTerm(String input) {
        String text = userKey(input).trim();
        return text.startsWith("@") ? text.substring(1).trim() : text;
    }

    static boolean matchesUser(String input, String name, String id) {
        String term = userTerm(input);
        return term.isEmpty() || userKey(id).contains(term)
                || (!isAccountQuery(input) && userKey(name).contains(term));
    }
}
