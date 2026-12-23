package jp.ac.meijou.android.a20260903teamwork;

import java.util.List;

final class RecipeShare {
    private RecipeShare() { }

    /** Plain text for other apps. Blank parts and empty sections are left out. */
    static String text(String title, String country, String ingredientsTitle, List<String> ingredients,
                       String stepsTitle, List<String> steps, String footer) {
        StringBuilder text = new StringBuilder(title);
        if (!country.isBlank()) text.append('\n').append(country);
        section(text, ingredientsTitle, ingredients);
        section(text, stepsTitle, steps);
        return text.append("\n\n").append(footer).toString();
    }

    private static void section(StringBuilder text, String title, List<String> lines) {
        if (lines.isEmpty()) return;
        text.append("\n\n【").append(title).append('】');
        for (String line : lines) text.append('\n').append(line);
    }
}
