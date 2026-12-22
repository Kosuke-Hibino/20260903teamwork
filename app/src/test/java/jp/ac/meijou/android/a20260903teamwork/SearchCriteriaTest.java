package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

import static org.junit.Assert.*;

public class SearchCriteriaTest {
    @Test public void searchUsesAllWordsAcrossTitleStoryAndIngredients() {
        FoodPostSummary post = new FoodPostSummary();
        post.title = "MANTI";
        post.story = "トルコの家庭料理";
        post.ingredientNames.add("ヨーグルト");
        assertTrue(new SearchCriteria("ｍａｎｔｉ　トルコ ﾖｰｸﾞﾙﾄ", false).matches(post));
        assertFalse(new SearchCriteria("manti ごはん", false).matches(post));
    }

    @Test public void recipeFilterCombinesWithSearchWords() {
        FoodPostSummary post = new FoodPostSummary();
        post.title = "野菜カレー";
        SearchCriteria criteria = new SearchCriteria("カレー", true);
        assertFalse(criteria.matches(post));
        post.hasRecipe = true;
        assertTrue(criteria.matches(post));
        post.title = "スープ";
        assertFalse(criteria.matches(post));
    }

    @Test public void userSearchMatchesNameOrIdWithoutAtSign() {
        assertTrue(SearchCriteria.matchesUser("elif", "Elif（サンプル）", null));
        assertTrue(SearchCriteria.matchesUser("リ", "エリフ", "demo_elif"));
        assertTrue(SearchCriteria.matchesUser("demo_elif", "Elif", "demo_elif"));
        assertTrue(SearchCriteria.matchesUser(" ＠ＥＬＩＦ ", "別名", "demo_elif"));
        assertFalse(SearchCriteria.matchesUser("@elif", "Elif", "other"));
    }

    @Test public void userSearchHandlesAccentsEmptyAndMissingFields() {
        assertTrue(SearchCriteria.matchesUser("ＳＯＦＩＡ", "Sofía", null));
        assertFalse(SearchCriteria.matchesUser("はな", "ばなな", null));
        assertTrue(SearchCriteria.matchesUser("", "Asha", null));
        assertFalse(SearchCriteria.matchesUser("mali", null, null));
    }

    @Test public void countryAndIngredientCombine() {
        FoodPostSummary post = new FoodPostSummary();
        post.countryCodes.add("IN");
        post.ingredientNames.add("鶏肉");
        assertTrue(new SearchCriteria("インド料理 鶏肉", false).matches(post));
        assertTrue(new SearchCriteria("India", false).matches(post));
        assertFalse(new SearchCriteria("タイ 鶏肉", false).matches(post));
    }

    @Test public void suggestionsCompleteTheLastWordAndUseRealPosts() {
        FoodPostSummary curry = new FoodPostSummary();
        curry.title = "チキンカレー";
        curry.hasRecipe = true;
        curry.countryCodes.add("IN");
        curry.ingredientNames.add("鶏肉");
        java.util.List<FoodPostSummary> posts = java.util.List.of(curry);
        assertTrue(SearchCriteria.suggestions("", posts).isEmpty());
        assertTrue(SearchCriteria.suggestions("イン", posts).contains("インド料理"));
        assertTrue(SearchCriteria.suggestions("インド カレ", posts).contains("インド チキンカレー"));
        assertTrue(SearchCriteria.suggestions("タイ カレ", posts).isEmpty());
        assertTrue(SearchCriteria.suggestions("鶏", posts).contains("鶏肉"));
        curry.hasRecipe = false;
        assertTrue(SearchCriteria.suggestions("鶏", posts).isEmpty());
    }

    @Test public void translationsAreSearchedAndSuggestedWithTheOriginal() {
        FoodPostSummary post = new FoodPostSummary();
        post.title = "Chickpea Curry";
        post.hasRecipe = true;
        post.ingredientNames.add("Chickpea");
        assertFalse(new SearchCriteria("カレー", true).matches(post));
        post.translations = java.util.List.of("ひよこ豆のカレー", "ヒヨコ豆");
        for (String query : new String[]{"カレー", "かれー", "ひよこ豆", "ヒヨコ豆 curry", "Chickpea"}) {
            assertTrue(query, new SearchCriteria(query, true).matches(post));
        }
        assertFalse(new SearchCriteria("スープ", true).matches(post));
        assertTrue(SearchCriteria.suggestions("カレ", java.util.List.of(post)).contains("ひよこ豆のカレー"));
        assertTrue(SearchCriteria.suggestions("ひよこ かれ", java.util.List.of(post)).contains("ひよこ ひよこ豆のカレー"));
    }

    @Test public void shortLatinNamesFallBackToEnglish() {
        assertEquals("en", SearchTranslations.language("und", "Pad Thai"));
        assertEquals("en", SearchTranslations.language("ja-Latn", "Ramen"));
        assertEquals("ko", SearchTranslations.language("ko", "김치찌개"));
        assertNull(SearchTranslations.language("und", "김치"));
    }

    @Test public void historyDistinguishesProfilesFromKeywordsAndTracksRenames() {
        SearchHistory.Entry term = new SearchHistory.Entry("Elif", "", "", false);
        SearchHistory.Entry person = new SearchHistory.Entry("Elif", "uid1", "elif", true);
        assertFalse(term.sameAs(person));
        assertFalse(person.sameAs(term));
        assertTrue(person.sameAs(new SearchHistory.Entry("New", "uid1", "new", true)));
        assertFalse(person.sameAs(new SearchHistory.Entry("Elif", "uid2", "other", true)));
        assertTrue(term.sameAs(new SearchHistory.Entry("elif", "", "", true)));
    }

    @Test public void onlyExplicitHandlesDefaultToUserResults() {
        assertFalse(SearchCriteria.isAccountQuery("カレー"));
        assertFalse(SearchCriteria.isAccountQuery("elif"));
        assertTrue(SearchCriteria.isAccountQuery("@elif"));
        assertTrue(SearchCriteria.isAccountQuery("　＠ＥＬＩＦ"));
    }
}
