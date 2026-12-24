package jp.ac.meijou.android.a20260903teamwork;

import org.junit.Test;
import jp.ac.meijou.android.a20260903teamwork.SocialLink.Site;
import static org.junit.Assert.*;

public class SocialLinkTest {
    @Test public void buildsTheUrlFromAUserName() {
        assertEquals("https://www.instagram.com/cook.jp", SocialLink.url(Site.INSTAGRAM, "cook.jp"));
        assertEquals("https://x.com/cook_1", SocialLink.url(Site.X, "@cook_1"));
        assertEquals("https://www.youtube.com/@料理", SocialLink.url(Site.YOUTUBE, "料理"));
        assertEquals("https://www.tiktok.com/@cook", SocialLink.url(Site.TIKTOK, "cook"));
        assertEquals("https://www.instagram.com/cook-1", SocialLink.url(Site.INSTAGRAM, "cook-1"));
        assertEquals("https://example.org/me?q=1", SocialLink.url(Site.OTHER, "https://example.org/me?q=1"));
    }

    @Test public void acceptsAPastedAccountUrl() {
        assertEquals("https://www.instagram.com/cook",
                SocialLink.url(Site.INSTAGRAM, "https://www.instagram.com/cook/?igsh=abc"));
        assertEquals("https://x.com/cook", SocialLink.url(Site.INSTAGRAM, "https://twitter.com/cook"));
        assertEquals("https://x.com/cook", SocialLink.url(Site.OTHER, "https://x.com/cook"));
    }

    @Test public void rejectsUnusableInput() {
        for (String input : new String[]{"", "@", "a b", "a/b", "a?b", "..", "http://x.com/a", "javascript:bad",
                "https://example.org/me", "a".repeat(101)}) {
            assertNull(input, SocialLink.url(Site.X, input));
        }
        for (String input : new String[]{"", "cook", "http://example.org", "https://a@example.org/"}) {
            assertNull(input, SocialLink.url(Site.OTHER, input));
        }
    }

    @Test public void recognizesStoredLinks() {
        assertEquals(new SocialLink(Site.TIKTOK, "cook"), SocialLink.parse("https://www.tiktok.com/@cook"));
        assertEquals(new SocialLink(Site.X, "cook"), SocialLink.parse("https://mobile.twitter.com/cook"));
        assertEquals(new SocialLink(Site.YOUTUBE, "料理"),
                SocialLink.parse("https://youtube.com/@%E6%96%99%E7%90%86"));
        for (String url : new String[]{"https://www.instagram.com/p/abc/", "https://www.youtube.com/watch?v=1",
                "https://x.com/", "https://notx.com/cook", "https://x.com.example.org/cook",
                "https://x.com:8443/cook", "https://github.com/cook"}) {
            assertEquals(new SocialLink(Site.OTHER, url), SocialLink.parse(url));
        }
    }

    @Test public void labelsAreShort() {
        assertEquals("Instagram  @cook", SocialLink.parse("https://www.instagram.com/cook").label());
        assertEquals("example.org/me", SocialLink.parse("https://example.org/me").label());
    }
}
