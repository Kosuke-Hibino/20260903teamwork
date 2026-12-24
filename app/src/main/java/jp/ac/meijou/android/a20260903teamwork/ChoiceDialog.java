package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.res.ColorStateList;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.shape.MaterialShapeDrawable;

import java.util.function.IntConsumer;

final class ChoiceDialog {
    private ChoiceDialog() { }

    static void show(Context context, int title, String[] labels, int selected, IntConsumer chosen) {
        var builder = new MaterialAlertDialogBuilder(context);
        builder.setTitle(title).setSingleChoiceItems(labels, selected, (dialog, which) -> {
            chosen.accept(which);
            dialog.dismiss();
        }).show();
        // Without elevation the plain surface color stays, as on the filter sheet.
        if (builder.getBackground() instanceof MaterialShapeDrawable shape) {
            shape.setFillColor(ColorStateList.valueOf(context.getColor(R.color.foodlink_surface)));
            shape.setElevation(0);
        }
    }
}
