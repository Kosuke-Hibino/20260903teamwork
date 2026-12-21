package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;

/**
 * 【言語表示ユーティリティクラス】
 * アプリの表示言語設定（日本語/英語）に応じて、国名・調理時間・難易度表記を動的に英和相互変換する
 */
public class LanguageUtils {

    /**
     * 国名表記の言語別変換 (例: 「日本 🇯🇵」←→「Japan 🇯🇵」)
     */
    public static String formatCountry(Context context, String rawCountry) {
        if (rawCountry == null || rawCountry.trim().isEmpty()) {
            return "";
        }

        String lang = AppSettings.getSavedLanguageCode(context);
        if ("en".equalsIgnoreCase(lang)) {
            if (rawCountry.contains("日本")) return "Japan 🇯🇵";
            if (rawCountry.contains("イタリア")) return "Italy 🇮🇹";
            if (rawCountry.contains("フランス")) return "France 🇫🇷";
            if (rawCountry.contains("中国")) return "China 🇨🇳";
            if (rawCountry.contains("韓国")) return "Korea 🇰🇷";
            if (rawCountry.contains("メキシコ")) return "Mexico 🇲🇽";
            if (rawCountry.contains("インド")) return "India 🇮🇳";
            if (rawCountry.contains("タイ")) return "Thailand 🇹🇭";
            if (rawCountry.contains("アメリカ")) return "USA 🇺🇸";
            if (rawCountry.contains("スペイン")) return "Spain 🇪🇸";
            if (rawCountry.contains("ベトナム")) return "Vietnam 🇻🇳";
            if (rawCountry.contains("トルコ")) return "Turkey 🇹🇷";
            if (rawCountry.contains("その他")) return "Other";
            if (rawCountry.contains("すべて")) return "All Countries";
        } else {
            if (rawCountry.contains("Japan")) return "日本 🇯🇵";
            if (rawCountry.contains("Italy")) return "イタリア 🇮🇹";
            if (rawCountry.contains("France")) return "フランス 🇫🇷";
            if (rawCountry.contains("China")) return "中国 🇨🇳";
            if (rawCountry.contains("Korea")) return "韓国 🇰🇷";
            if (rawCountry.contains("Mexico")) return "メキシコ 🇲🇽";
            if (rawCountry.contains("India")) return "インド 🇮🇳";
            if (rawCountry.contains("Thailand")) return "タイ 🇹🇭";
            if (rawCountry.contains("USA")) return "アメリカ 🇺🇸";
            if (rawCountry.contains("Spain")) return "スペイン 🇪🇸";
            if (rawCountry.contains("Vietnam")) return "ベトナム 🇻🇳";
            if (rawCountry.contains("Turkey")) return "トルコ 🇹🇷";
            if (rawCountry.contains("Other")) return "その他";
            if (rawCountry.contains("All Countries")) return "すべて";
        }
        return rawCountry;
    }

    /**
     * 調理時間表記の言語別変換 (例: 「15分 ⏱️」←→「15 mins ⏱️」)
     */
    public static String formatCookingTime(Context context, String rawTime) {
        if (rawTime == null || rawTime.trim().isEmpty() || rawTime.contains("指定なし") || rawTime.contains("Any")) {
            return "";
        }

        String lang = AppSettings.getSavedLanguageCode(context);
        if ("en".equalsIgnoreCase(lang)) {
            if (rawTime.contains("5分以内")) return "Under 5 mins ⏱️";
            if (rawTime.contains("15分")) return "15 mins ⏱️";
            if (rawTime.contains("30分")) return "30 mins ⏱️";
            if (rawTime.contains("45分")) return "45 mins ⏱️";
            if (rawTime.contains("60分以上")) return "60+ mins ⏱️";
        } else {
            if (rawTime.contains("Under 5 mins")) return "5分以内 ⏱️";
            if (rawTime.contains("15 mins")) return "15分 ⏱️";
            if (rawTime.contains("30 mins")) return "30分 ⏱️";
            if (rawTime.contains("45 mins")) return "45分 ⏱️";
            if (rawTime.contains("60+ mins")) return "60分以上 ⏱️";
        }
        return rawTime;
    }

    /**
     * 難易度表記の言語別変換 (例: 「本格的 ★★★」←→「Hard ★★★」)
     */
    public static String formatDifficulty(Context context, String rawDiff) {
        if (rawDiff == null || rawDiff.trim().isEmpty() || rawDiff.contains("指定なし") || rawDiff.contains("Any")) {
            return "";
        }

        String lang = AppSettings.getSavedLanguageCode(context);
        if ("en".equalsIgnoreCase(lang)) {
            if (rawDiff.contains("簡単")) return "Easy ★☆☆";
            if (rawDiff.contains("普通")) return "Medium ★★☆";
            if (rawDiff.contains("本格的")) return "Hard ★★★";
        } else {
            if (rawDiff.contains("Easy")) return "簡単 ★☆☆";
            if (rawDiff.contains("Medium")) return "普通 ★★☆";
            if (rawDiff.contains("Hard")) return "本格的 ★★★";
        }
        return rawDiff;
    }
}