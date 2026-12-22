package jp.ac.meijou.android.a20260903teamwork.model;

import java.util.HashMap;
import java.util.Map;

public class RecipeStep {
    public String id = "";
    public int order;
    public String title = "";
    public String body;
    public String imageUrl = "";

    public RecipeStep(int order, String body) {
        this.order = order;
        this.body = body;
    }

    public RecipeStep(String id, int order, String title, String body,
                      String imageUrl) {
        this.id = id;
        this.order = order;
        this.title = title;
        this.body = body;
        this.imageUrl = imageUrl;
    }

    public Map<String, Object> toMap() {
        Map<String, Object> value = new HashMap<>();
        value.put("id", id);
        value.put("order", order);
        value.put("title", title);
        value.put("body", body);
        value.put("imageUrl", imageUrl);
        return value;
    }
}
