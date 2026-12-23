package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import static org.junit.Assert.*;

public class ScreenTranslationTest {
    private final ScreenTranslation mode = new ScreenTranslation();

    private class Row implements ScreenTranslation.Item {
        boolean bound = true;
        boolean translated;
        int renders;
        @Override public boolean current() { return bound; }
        @Override public void render() {
            renders++;
            translated = mode.translating();
        }
    }

    @Test public void newRowsFollowTheCurrentChoice() {
        mode.select(true, false);
        Row first = new Row();
        mode.register(first);
        assertTrue(first.translated);
        mode.select(true, true);
        Row nextPage = new Row();
        mode.register(nextPage);
        assertFalse(first.translated);
        assertFalse(nextPage.translated);
        mode.select(true, false);
        assertTrue(first.translated);
        assertTrue(nextPage.translated);
    }

    @Test public void recycledItemsNeverOverwriteTheirReplacement() {
        Row old = new Row();
        mode.register(old);
        old.bound = false;
        Row replacement = new Row();
        mode.register(replacement);
        mode.select(true, false);
        assertEquals(1, old.renders);
        assertTrue(replacement.translated);
    }

    @Test public void restoreIsScreenLocalAndSettingsTakePriority() {
        mode.select(true, true);
        ScreenTranslation restored = new ScreenTranslation();
        restored.select(true, mode.original());
        mode.select(true, false);
        assertTrue(restored.original());
        assertTrue(mode.translating());
        restored.select(false, true);
        assertFalse(restored.translating());
        assertFalse(restored.original());
    }
}
