package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.HashMap;
import java.util.Map;

public class Ingredient {
    public String id = "";
    public String name;
    public String amount;
    public String unit = "";
    public String note = "";
    public boolean optional;

    public Ingredient(String name, String amount) {
        this.name = name;
        this.amount = amount;
    }

    public Ingredient(String id, String name, String amount, String unit,
                      String note, boolean optional) {
        this.id = id;
        this.name = name;
        this.amount = amount;
        this.unit = unit;
        this.note = note;
        this.optional = optional;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> value = new HashMap<>();
        value.put("name", name);
        value.put("amount", amount);
        value.put("id", id);
        value.put("unit", unit);
        value.put("note", note);

        value.put("optional", optional);
        return value;
    }
}
