package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;
import android.text.InputFilter;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import jp.ac.meijou.android.a20260903teamwork.data.ReportRepository;

public final class ReportDialog {
    private ReportDialog() { }
    public static void show(Context context, String targetType, String targetId, String targetUserId) {
        String currentUserId = FirebaseAuth.getInstance().getUid();
        if (currentUserId == null || currentUserId.equals(targetUserId)) {
            Toast.makeText(context, R.string.cannot_report_yourself, Toast.LENGTH_SHORT).show(); return;
        }
        String[] reasons = context.getResources().getStringArray(R.array.report_reasons);
        final int[] selected = {0};
        EditText details = new EditText(context); details.setHint(R.string.report_details_hint);
        details.setMaxLines(4); details.setFilters(new InputFilter[]{new InputFilter.LengthFilter(300)});
        LinearLayout container = new LinearLayout(context); container.setPadding(48, 0, 48, 0); container.addView(details);
        new MaterialAlertDialogBuilder(context).setTitle(R.string.report_title)
                .setSingleChoiceItems(reasons, 0, (dialog, which) -> selected[0] = which)
                .setView(container).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.submit_report, (dialog, which) -> new ReportRepository().submit(
                        currentUserId, targetType, targetId, targetUserId, reasons[selected[0]],
                        details.getText() == null ? "" : details.getText().toString().trim(), successful ->
                                Toast.makeText(context, successful ? R.string.report_submitted : R.string.report_failed,
                                        Toast.LENGTH_LONG).show())).show();
    }
}
