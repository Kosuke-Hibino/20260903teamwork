package jp.ac.meijou.android.a20260903teamwork.data;

import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class UserProfileValidationTest {
    @Test public void handlesAreLowercaseAndBounded() {
        assertTrue(UserRepository.validHandle("abc"));
        assertTrue(UserRepository.validHandle("cook_123"));
        assertTrue(UserRepository.validHandle("abcdefghijklmnopqrstuvwx"));
        assertFalse(UserRepository.validHandle("abcdefghijklmnopqrstuvwxy"));
        assertFalse(UserRepository.validHandle("ab"));
        assertFalse(UserRepository.validHandle("A/b"));
        assertFalse(UserRepository.validHandle("ABC"));
    }

    @Test public void socialLinkAllowsOnlyOptionalPublicHttpsUrl() {
        assertTrue(UserRepository.validSocialLink(""));
        assertTrue(UserRepository.validSocialLink("https://example.org/@cook?q=1#start"));
        assertFalse(UserRepository.validSocialLink("http://example.org/me"));
        assertFalse(UserRepository.validSocialLink("https://example.org@other.org/me"));
        assertFalse(UserRepository.validSocialLink("https://"));
        assertFalse(UserRepository.validSocialLink("javascript:void(0)"));
        assertFalse(UserRepository.validSocialLink("https://example.org/with space"));
        assertFalse(UserRepository.validSocialLink("https://example.org/" + "a".repeat(300)));
    }
}
