package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

/** Needs Wi-Fi the first time, to download the Japanese language model. */
@RunWith(AndroidJUnit4.class)
public class SearchTranslationsTest {
    private static final String ID = "search-translation-test";

    private static FoodPostSummary dish(String title) {
        FoodPostSummary post = new FoodPostSummary();
        post.id = ID;
        post.title = title;
        post.story = "A simple curry that my family cooks at home every week.";
        post.ingredientNames.add("Onion");
        post.hasRecipe = true;
        return post;
    }

    @Test public void englishDishIsFoundInJapaneseAndSaved() throws Exception {
        var test = InstrumentationRegistry.getInstrumentation();
        Context app = test.getTargetContext();
        var store = app.getSharedPreferences("search_translations.ja", Context.MODE_PRIVATE);
        store.edit().remove(ID).commit();
        var changed = new CountDownLatch(1);
        var holder = new SearchTranslations[2];
        FoodPostSummary post = dish("Chicken Curry");
        try {
            test.runOnMainSync(() -> {
                holder[0] = new SearchTranslations(app, "ja", changed::countDown);
                holder[0].request(List.of(post));
            });
            assertTrue("translation timed out", changed.await(50, TimeUnit.SECONDS));
            test.runOnMainSync(() -> {
                assertEquals(SearchTranslations.Status.READY, holder[0].status());
                assertTrue(post.translations.toString(), new SearchCriteria("カレー", true).matches(post));
                assertTrue(new SearchCriteria("curry", true).matches(post));
                holder[1] = new SearchTranslations(app, "ja", () -> {});
                FoodPostSummary again = dish("Chicken Curry");
                holder[1].request(List.of(again));
                assertEquals(post.translations, again.translations);
                FoodPostSummary edited = dish("Tomato Soup");
                holder[1].request(List.of(edited));
                assertTrue(edited.translations.isEmpty());
                assertFalse(new SearchCriteria("カレー", true).matches(edited));
            });
        } finally {
            test.runOnMainSync(() -> {
                for (var translations : holder) if (translations != null) translations.close();
            });
            store.edit().remove(ID).commit();
        }
    }
}
