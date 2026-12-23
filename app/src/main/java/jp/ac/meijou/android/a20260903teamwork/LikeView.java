package jp.ac.meijou.android.a20260903teamwork;

import android.widget.TextView;

/** Heart and total, shared by the cards and the dish screen. */
final class LikeView {
    private LikeView() { }

    static void show(TextView view, boolean liked, int count) {
        view.setText(String.valueOf(count));
        view.setCompoundDrawablesRelativeWithIntrinsicBounds(
                liked ? R.drawable.ic_heart_filled : R.drawable.ic_heart_outline, 0, 0, 0);
        view.setContentDescription(view.getContext().getString(liked ? R.string.like_on : R.string.like_off, count));
    }
}
