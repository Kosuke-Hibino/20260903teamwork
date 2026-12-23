package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.os.Bundle;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** One display choice for a screen, including child lists and subsequently bound rows. */
public final class TranslationBar extends LinearLayout {
    private static final String ORIGINAL = "translation.original";
    private final ScreenTranslation mode = new ScreenTranslation();
    private final TextView action;
    private final ImageView badge;
    private boolean available = true;

    public TranslationBar(Context context, AttributeSet attrs) {
        super(context, attrs);
        inflate(context, R.layout.view_translation_bar, this);
        setGravity(Gravity.CENTER_VERTICAL);
        int inset = Math.round(8 * getResources().getDisplayMetrics().density);
        setPaddingRelative(2 * inset, 0, 2 * inset, 0);
        action = findViewById(R.id.translation_action);
        badge = findViewById(R.id.translation_badge);
        // The gray logo is hard to read on dark, so use a single light color there.
        if (!getResources().getBoolean(R.bool.light_system_bars)) {
            badge.setColorFilter(context.getColor(R.color.foodlink_charcoal));
        }
        action.setOnClickListener(v -> {
            mode.select(mode.enabled(), !mode.original());
            update();
        });
    }

    void restore(Bundle state) {
        mode.select(PostTranslation.enabled(getContext()), state != null && state.getBoolean(ORIGINAL));
        update();
    }

    void save(Bundle state) {
        state.putBoolean(ORIGINAL, mode.original());
    }

    void refreshSetting() {
        boolean next = PostTranslation.enabled(getContext());
        if (mode.enabled() == next) return;
        mode.select(next, false);
        update();
    }

    void setAvailable(boolean value) {
        available = value;
        setVisibility(mode.enabled() && available ? VISIBLE : GONE);
    }

    boolean translating() { return mode.translating(); }

    void register(PostTranslation item) {
        mode.register(item);
    }

    private void update() {
        setAvailable(available);
        boolean original = mode.original();
        action.setText(original ? R.string.show_translation : R.string.show_original);
        badge.setVisibility(original ? INVISIBLE : VISIBLE);
    }

    @Override protected void onMeasure(int widthSpec, int heightSpec) {
        int width = MeasureSpec.getSize(widthSpec) - getPaddingLeft() - getPaddingRight();
        int longer = (int) Math.ceil(Math.max(
                action.getPaint().measureText(getContext().getString(R.string.show_original)),
                action.getPaint().measureText(getContext().getString(R.string.show_translation))));
        int target = Math.max(1, Math.min(width / 2, longer + action.getPaddingLeft() + action.getPaddingRight()));
        action.getLayoutParams().width = target;
        super.onMeasure(widthSpec, heightSpec);
    }
}
