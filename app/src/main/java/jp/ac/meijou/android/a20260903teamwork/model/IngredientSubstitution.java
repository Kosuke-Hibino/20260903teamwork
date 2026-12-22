package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.List;

public class IngredientSubstitution {
    public final String originalIngredient;
    public final String substituteIngredient;
    public final String amountGuide;
    public final String difference;
    public final String note;
    public final List<String> availableCountryCodes;

    public IngredientSubstitution(String originalIngredient, String substituteIngredient) {
        this(originalIngredient, substituteIngredient, "", "", "", new ArrayList<>());
    }

    public IngredientSubstitution(String originalIngredient, String substituteIngredient,
                                  String amountGuide, String difference, String note,
                                  List<String> availableCountryCodes) {
        this.originalIngredient = originalIngredient;
        this.substituteIngredient = substituteIngredient;
        this.amountGuide = amountGuide;
        this.difference = difference;
        this.note = note;
        this.availableCountryCodes = new ArrayList<>(availableCountryCodes);
    }

    public Map<String, Object> toMap() {
        Map<String, Object> value = new HashMap<>();
        value.put("originalIngredient", originalIngredient);
        value.put("substituteIngredient", substituteIngredient);
        value.put("amountGuide", amountGuide);
        value.put("difference", difference);
        value.put("note", note);
        value.put("availableCountryCodes", availableCountryCodes);
        return value;
    }
}
