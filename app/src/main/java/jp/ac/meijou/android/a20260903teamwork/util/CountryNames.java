package jp.ac.meijou.android.a20260903teamwork.util;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class CountryNames {
    public static final String[] LABELS = {"日本", "韓国", "中国", "台湾", "タイ", "ベトナム", "インド", "トルコ", "イタリア", "フランス", "スペイン", "メキシコ", "ブラジル", "アメリカ", "その他"};
    public static final String[] CODES = {"JP", "KR", "CN", "TW", "TH", "VN", "IN", "TR", "IT", "FR", "ES", "MX", "BR", "US", "OTHER"};
    private static final Map<String, String> NAMES = new HashMap<>();

    static {
        NAMES.put("JP", "日本"); NAMES.put("KR", "韓国");
        NAMES.put("CN", "中国"); NAMES.put("TW", "台湾");
        NAMES.put("TH", "タイ"); NAMES.put("VN", "ベトナム");
        NAMES.put("IN", "インド"); NAMES.put("TR", "トルコ");
        NAMES.put("IT", "イタリア"); NAMES.put("FR", "フランス");
        NAMES.put("ES", "スペイン"); NAMES.put("MX", "メキシコ");
        NAMES.put("BR", "ブラジル"); NAMES.put("US", "アメリカ");
        NAMES.put("OTHER", "その他の地域");
    }

    private CountryNames() { }

    public static String join(List<String> codes, java.util.Locale locale) {
        if ("en".equals(locale.getLanguage())) {
            if (codes == null || codes.isEmpty()) return "Unspecified";
            java.util.StringJoiner names = new java.util.StringJoiner(", ");
            for (String code : codes) names.add(name(code, locale));
            return names.toString();
        }
        if (codes == null || codes.isEmpty()) return "国・地域未設定";
        StringBuilder result = new StringBuilder();
        for (String code : codes) {
            if (result.length() > 0) result.append("・");
            result.append(name(code));
        }
        return result.toString();
    }

    public static String name(String code, java.util.Locale locale) {
        if (!"en".equals(locale.getLanguage())) return name(code);
        if (code == null || code.isBlank()) return "Unspecified";
        if ("OTHER".equals(code)) return "Other";
        return new java.util.Locale("", code).getDisplayCountry(java.util.Locale.ENGLISH);
    }

    public static String name(String code) {
        return code == null || code.isBlank() ? "未設定" : NAMES.getOrDefault(code, new java.util.Locale("", code).getDisplayCountry(java.util.Locale.JAPAN));
    }

    public static String codeFor(String label) {
        for (int index = 0; index < LABELS.length; index++) {
            if (LABELS[index].equals(label)) return CODES[index];
        }
        return null;
    }
}
