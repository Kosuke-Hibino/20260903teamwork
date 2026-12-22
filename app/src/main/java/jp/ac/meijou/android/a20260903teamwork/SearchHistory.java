package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;

import java.util.ArrayList;
import java.util.List;

/** Local to this installation. Never mix a guest's queries with a signed-in user's. */
public final class SearchHistory {
    private static final int LIMIT = 20;
    private final SharedPreferences store;

    public SearchHistory(Context context, String uid) {
        String scope = uid == null ? "guest" : "account-" + uid;
        store = context.getSharedPreferences("foodlink.search." + scope, Context.MODE_PRIVATE);
    }

    public static void clearAll(Context context, String uid) {
        new SearchHistory(context, uid).store.edit().clear().apply();
    }

    static final class Entry {
        final String text, uid, handle;
        final boolean users;

        Entry(String text, String uid, String handle, boolean users) {
            this.text = text;
            this.uid = uid;
            this.handle = handle;
            this.users = users;
        }

        boolean sameAs(Entry other) {
            if (!uid.isEmpty()) return uid.equals(other.uid);
            return other.uid.isEmpty() && text.equalsIgnoreCase(other.text);
        }
    }

    List<Entry> recent() {
        List<Entry> items = new ArrayList<>();
        if (!store.contains("recent")) {
            // Older versions only stored search terms, never a profile UID.
            for (String key : new String[]{"dishes", "users"}) {
                JSONArray old = read(key);
                for (int i = 0; i < old.length() && items.size() < LIMIT; i++) {
                    String term = old.optString(i, "").trim();
                    if (!term.isEmpty()) items.add(new Entry(term, "", "", key.equals("users")));
                }
            }
            persist(items);
            return items;
        }
        JSONArray entries = read("recent");
        for (int i = 0; i < entries.length() && items.size() < LIMIT; i++) {
            JSONArray row = entries.optJSONArray(i);
            if (row != null && !row.optString(0).isEmpty()) {
                items.add(new Entry(row.optString(0), row.optString(1), row.optString(2), row.optBoolean(3)));
            }
        }
        return items;
    }

    private JSONArray read(String key) {
        try {
            return new JSONArray(store.getString(key, "[]"));
        } catch (org.json.JSONException ignored) {
            return new JSONArray();
        }
    }

    void save(Entry entry) {
        if (entry.text.isBlank()) return;
        List<Entry> entries = recent();
        entries.removeIf(entry::sameAs);
        entries.add(0, entry);
        if (entries.size() > LIMIT) entries.remove(LIMIT);
        persist(entries);
    }

    void remove(Entry entry) {
        List<Entry> entries = recent();
        entries.removeIf(entry::sameAs);
        persist(entries);
    }

    private void persist(List<Entry> entries) {
        JSONArray rows = new JSONArray();
        for (Entry entry : entries) {
            rows.put(new JSONArray().put(entry.text).put(entry.uid).put(entry.handle).put(entry.users));
        }
        store.edit().remove("dishes").remove("users").putString("recent", rows.toString()).apply();
    }

    void clear() { persist(new ArrayList<>()); }
}
