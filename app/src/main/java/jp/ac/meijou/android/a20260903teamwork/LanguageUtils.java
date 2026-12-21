package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;

/**
 * 【言語表示ユーティリティクラス】
 * アプリの表示言語設定（日本語/英語）に応じて、国名表記を「日本 🇯🇵」←→「Japan 🇯🇵」などに動的変換を担当
 */
public class LanguageUtils {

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
}