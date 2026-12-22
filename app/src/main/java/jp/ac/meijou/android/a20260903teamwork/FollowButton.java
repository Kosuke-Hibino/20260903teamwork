package jp.ac.meijou.android.a20260903teamwork;

import android.view.View;
import android.widget.Button;
import android.widget.Toast;
import androidx.fragment.app.FragmentActivity;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import jp.ac.meijou.android.a20260903teamwork.data.FollowRepository;

public final class FollowButton {
    private FollowButton() {}

    public static void bind(FragmentActivity activity, Button button, String targetUid) {
        bind(activity, button, targetUid, () -> {});
    }

    static void bind(FragmentActivity activity, Button button, String targetUid, Runnable onChange) {
        String uid = FirebaseAuth.getInstance().getUid();
        Object token = new Object();
        button.setTag(token);
        if (targetUid == null || targetUid.isBlank() || targetUid.equals(uid)) {
            button.setVisibility(View.GONE);
            return;
        }
        button.setVisibility(View.VISIBLE);
        button.setText(R.string.profile_follow);
        if (uid == null) {
            button.setEnabled(true);
            button.setOnClickListener(v -> GuestGate.openLogin(activity));
            return;
        }
        button.setEnabled(false);
        FollowRepository repository = new FollowRepository();
        repository.get(uid, targetUid).addOnCompleteListener(task -> {
            if (button.getTag() != token || activity.isFinishing() || activity.isDestroyed()) return;
            button.setEnabled(true);
            if (!task.isSuccessful()) {
                button.setText(R.string.retry);
                button.setOnClickListener(v -> bind(activity, button, targetUid, onChange));
                return;
            }
            boolean following = task.getResult().exists();
            button.setText(following ? R.string.profile_following : R.string.profile_follow);
            Runnable toggle = () -> {
                if (!uid.equals(FirebaseAuth.getInstance().getUid()) || button.getTag() != token) return;
                button.setEnabled(false);
                repository.setFollowing(uid, targetUid, !following).addOnCompleteListener(done -> {
                    if (button.getTag() != token || activity.isFinishing() || activity.isDestroyed()) return;
                    if (!done.isSuccessful()) {
                        Toast.makeText(activity, R.string.profile_follow_failed, Toast.LENGTH_SHORT).show();
                    }
                    bind(activity, button, targetUid, onChange);
                    if (done.isSuccessful()) onChange.run();
                });
            };
            button.setOnClickListener(v -> {
                if (!following) { toggle.run(); return; }
                new MaterialAlertDialogBuilder(activity)
                        .setTitle(R.string.profile_unfollow_question)
                        .setPositiveButton(R.string.profile_unfollow, (dialog, which) -> toggle.run())
                        .setNegativeButton(android.R.string.cancel, null).show();
            });
        });
    }
}
