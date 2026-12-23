package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import static org.junit.Assert.*;

public class CountryPickerTest {
    @Test public void normalizesCountryQueries() {
        assertEquals("jp", CountryPickerActivity.normalize("　ＪＰ "));
        assertEquals("thailand", CountryPickerActivity.normalize("Thailand"));
        assertEquals("タイ", CountryPickerActivity.normalize("たい"));
        assertEquals("タイ", CountryPickerActivity.normalize("ﾀｲ"));
    }

    @Test public void storesOnlyValidCountryCodes() {
        assertTrue(CountryPickerActivity.valid("JP"));
        assertFalse(CountryPickerActivity.valid("日本"));
        assertFalse(CountryPickerActivity.valid(""));
        assertFalse(CountryPickerActivity.valid(null));
    }
}
