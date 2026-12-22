package jp.ac.meijou.android.a20260903teamwork;

import android.content.res.Configuration;
import android.os.Bundle;
import android.view.ContextThemeWrapper;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.TextView;
import androidx.test.platform.app.InstrumentationRegistry;
import org.junit.Test;
import java.util.Locale;
import static org.junit.Assert.*;

public class TranslationLayoutTest {
    @Test public void oneBarPerScreenAndNoneInRows() {
        var test = InstrumentationRegistry.getInstrumentation();
        test.runOnMainSync(() -> {
            var context = new ContextThemeWrapper(test.getTargetContext(), R.style.Theme__20260903teamwork);
            var inflater = LayoutInflater.from(context);
            for (int layout : new int[]{R.layout.fragment_home, R.layout.fragment_profile, R.layout.activity_post_detail}) {
                View screen = inflater.inflate(layout, null);
                assertTrue(screen.findViewById(R.id.translation_bar) instanceof TranslationBar);
            }
            for (int layout : new int[]{R.layout.item_search_post, R.layout.item_food_post, R.layout.item_made_it}) {
                assertNull(inflater.inflate(layout, null).findViewById(R.id.translation_bar));
            }
        });
    }

    @Test public void togglingKeepsSelectionAcrossRotationAndNewRows() {
        var test = InstrumentationRegistry.getInstrumentation();
        test.runOnMainSync(() -> {
            var app = test.getTargetContext();
            boolean before = PostTranslation.enabled(app);
            try {
                PostTranslation.setEnabled(app, true);
                for (Locale locale : new Locale[]{Locale.ENGLISH, Locale.JAPANESE}) {
                    for (float scale : new float[]{1f, 1.5f}) {
                        Configuration config = new Configuration(app.getResources().getConfiguration());
                        config.setLocale(locale);
                        config.fontScale = scale;
                        var context = new ContextThemeWrapper(app.createConfigurationContext(config),
                                R.style.Theme__20260903teamwork);
                        var bar = new TranslationBar(context, null);
                        bar.restore(null);
                        for (int dp : new int[]{320, 390, 640}) {
                            int width = Math.round(context.getResources().getDisplayMetrics().density * dp);
                            assertTrue(bar.translating());
                            measure(bar, width);
                            View action = bar.findViewById(R.id.translation_action);
                            int x = action.getLeft();
                            assertTrue(bar.findViewById(R.id.translation_badge).getRight() <= x);
                            action.performClick();
                            measure(bar, width);
                            assertEquals(x, action.getLeft());
                            assertFalse(bar.translating());
                            Bundle state = new Bundle();
                            bar.save(state);
                            bar = new TranslationBar(context, null);
                            bar.restore(state);
                            assertFalse(bar.translating());
                            bar.setAvailable(false);
                            assertEquals(View.GONE, bar.getVisibility());
                            bar.setAvailable(true);
                            assertEquals(View.VISIBLE, bar.getVisibility());
                            bar.findViewById(R.id.translation_action).performClick();
                        }
                        bar.findViewById(R.id.translation_action).performClick();
                        TextView row = new TextView(context);
                        var old = new PostTranslation(bar).add(row, "first", "", "");
                        old.start();
                        assertEquals("first", row.getText().toString());
                        new PostTranslation(bar).add(row, "second", "", "").start();
                        assertFalse(old.current());
                        assertEquals("second", row.getText().toString());
                    }
                }
            } finally {
                PostTranslation.setEnabled(app, before);
            }
        });
    }

    private static void measure(View view, int width) {
        view.measure(View.MeasureSpec.makeMeasureSpec(width, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, width, view.getMeasuredHeight());
    }
}
