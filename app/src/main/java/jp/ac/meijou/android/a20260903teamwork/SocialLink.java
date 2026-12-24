package jp.ac.meijou.android.a20260903teamwork;

import java.net.URI;
import java.util.Locale;

import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;

/** A profile link shown as a service and a user name. Only the URL is stored. */
record SocialLink(Site site, String name) {
    enum Site {
        INSTAGRAM("Instagram", "https://www.instagram.com/"),
        X("X", "https://x.com/"),
        YOUTUBE("YouTube", "https://www.youtube.com/@"),
        TIKTOK("TikTok", "https://www.tiktok.com/@"),
        GITHUB("GitHub", "https://github.com/"),
        OTHER("", "");

        final String label;
        final String prefix;

        Site(String label, String prefix) {
            this.label = label;
            this.prefix = prefix;
        }
    }

    /** Links that are not a plain account page of a known service stay as they are. */
    static SocialLink parse(String url) {
        SocialLink other = new SocialLink(Site.OTHER, url);
        if (url.isEmpty() || !UserRepository.validSocialLink(url)) return other;
        URI uri = URI.create(url);
        if (uri.getPort() != -1) return other;
        Site site = switch (uri.getHost().toLowerCase(Locale.ROOT).replaceFirst("^(www|m|mobile)\\.", "")) {
            case "instagram.com" -> Site.INSTAGRAM;
            case "x.com", "twitter.com" -> Site.X;
            case "youtube.com" -> Site.YOUTUBE;
            case "tiktok.com" -> Site.TIKTOK;
            case "github.com" -> Site.GITHUB;
            default -> Site.OTHER;
        };
        String name = uri.getPath().replaceFirst("^/", "").replaceFirst("/$", "");
        if (site.prefix.endsWith("@")) {
            if (!name.startsWith("@")) return other;
            name = name.substring(1);
        }
        return site != Site.OTHER && validName(name) ? new SocialLink(site, name) : other;
    }

    /** The URL to store, or null when the input cannot be used. A pasted account URL is accepted for any service. */
    static String url(Site site, String input) {
        if (site == Site.OTHER || input.startsWith("https://")) {
            SocialLink link = parse(input);
            if (link.site != Site.OTHER) return link.site.prefix + link.name;
            return site == Site.OTHER && !input.isEmpty() && UserRepository.validSocialLink(input) ? input : null;
        }
        String name = input.startsWith("@") ? input.substring(1) : input;
        String url = site.prefix + name;
        return validName(name) && UserRepository.validSocialLink(url) ? url : null;
    }

    /** "Instagram  @name", or the address without https:// */
    String label() {
        return site == Site.OTHER ? name.replaceFirst("^https://", "") : site.label + "  @" + name;
    }

    // YouTube also allows names in Japanese and other scripts.
    private static boolean validName(String name) {
        return name.length() <= 100 && name.matches("[\\p{L}\\p{M}\\p{N}._\\-・]+") && !name.matches("\\.+");
    }
}
