package jp.ac.meijou.android.a20260903teamwork;

import java.util.List;
import java.util.Locale;
import org.junit.Test;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;
import static org.junit.Assert.assertEquals;

public class DisplayLanguageTest {
    @Test public void countryLabelsRespectLanguageWithoutChangingSearchNames() {
        var codes = List.of("JP", "FR");
        assertEquals("Japan, France", CountryNames.join(codes, Locale.ENGLISH));
        assertEquals("日本・フランス", CountryNames.join(codes, Locale.JAPAN));
        assertEquals("フランス", CountryNames.name("FR"));
    }

    @Test public void ratingLabelsUseTheSelectedLanguage() {
        var rating = new DishOrder.Rating();
        rating.add(null);
        assertEquals("", rating.label(Locale.ENGLISH));
        assertEquals("", rating.label(Locale.JAPAN));
        rating.add(5L);
        rating.add(4L);
        assertEquals("★ 4.5 (2)", rating.label(Locale.ENGLISH));
        assertEquals("★ 4.5（2件）", rating.label(Locale.JAPAN));
    }
}
