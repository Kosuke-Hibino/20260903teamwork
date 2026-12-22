package jp.ac.meijou.android.a20260903teamwork;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Set;
import java.util.WeakHashMap;

/** A row stays registered while its views own the binding, including cached recycler rows. */
final class ScreenTranslation {
    interface Item {
        boolean current();
        void render();
    }

    private final Set<Item> items = Collections.newSetFromMap(new WeakHashMap<>());
    private boolean enabled;
    private boolean original;

    boolean enabled() { return enabled; }
    boolean original() { return original; }
    boolean translating() { return enabled && !original; }

    void register(Item item) {
        items.add(item);
        item.render();
    }

    void select(boolean enabled, boolean original) {
        this.enabled = enabled;
        this.original = enabled && original;
        for (Item item : new ArrayList<>(items)) {
            if (item.current()) item.render();
            else items.remove(item);
        }
    }
}
