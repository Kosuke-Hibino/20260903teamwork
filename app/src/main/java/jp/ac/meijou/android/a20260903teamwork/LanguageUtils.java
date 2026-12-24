package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;

/**
 * 【言語表示ユーティリティクラス】
 * 調理時間および難易度表記を動的に言語別（英語/日本語）にフォーマット変換する
 */
public class LanguageUtils {

    /** 「30分  |  簡単 ★☆☆」のようにつなげる。どちらもなければ空文字 */
    public static String tags(Context context, String rawTime, String rawDiff) {
        String time = formatCookingTime(context, rawTime);
        String difficulty = formatDifficulty(context, rawDiff);
        return time.isEmpty() || difficulty.isEmpty() ? time + difficulty : time + "  |  " + difficulty;
    }

    public static String formatCookingTime(Context context, String rawTime) {
        if (rawTime == null || rawTime.trim().isEmpty() || rawTime.contains("指定なし") || rawTime.contains("Any")) {
            return "";
        }

        String lang = context.getResources().getConfiguration().getLocales().get(0).getLanguage();
        if ("en".equalsIgnoreCase(lang)) {
            if (rawTime.contains("5分以内")) return "Under 5 mins";
            if (rawTime.contains("10分")) return "10 mins";
            if (rawTime.contains("15分")) return "15 mins";
            if (rawTime.contains("20分")) return "20 mins";
            if (rawTime.contains("30分")) return "30 mins";
            if (rawTime.contains("45分")) return "45 mins";
            if (rawTime.contains("60分以上")) return "60+ mins";
        } else {
            if (rawTime.contains("Under 5 mins")) return "5分以内";
            if (rawTime.contains("10 mins")) return "10分";
            if (rawTime.contains("15 mins")) return "15分";
            if (rawTime.contains("20 mins")) return "20分";
            if (rawTime.contains("30 mins")) return "30分";
            if (rawTime.contains("45 mins")) return "45分";
            if (rawTime.contains("60+ mins")) return "60分以上";
        }
        return rawTime.replace("⏱️", "").trim();
    }

    public static String formatDifficulty(Context context, String rawDiff) {
        if (rawDiff == null || rawDiff.trim().isEmpty() || rawDiff.contains("指定なし") || rawDiff.contains("Any")) {
            return "";
        }

        String lang = context.getResources().getConfiguration().getLocales().get(0).getLanguage();
        if ("en".equalsIgnoreCase(lang)) {
            if (rawDiff.contains("簡単")) return "Easy ★☆☆";
            if (rawDiff.contains("普通")) return "Medium ★★☆";
            if (rawDiff.contains("本格的")) return "Hard ★★★";
        } else {
            if (rawDiff.contains("Easy")) return "簡単 ★☆☆";
            if (rawDiff.contains("Medium")) return "普通 ★★☆";
            if (rawDiff.contains("Hard")) return "本格的 ★★★";
        }
        return rawDiff.replace("⭐", "").trim();
    }
}