package jp.ac.meijou.android.a20260903teamwork;

import android.app.Activity;
import android.content.Intent;
import android.widget.Toast;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FirebaseFirestore;

public final class AuthFlowRouter {

    private AuthFlowRouter() {
    }

    public static void route(Activity activity, Runnable onFailure) {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            openAndClear(activity, WelcomeActivity.class);
            return;
        }

        FirebaseFirestore.getInstance().collection("users").document(user.getUid()).get()
                .addOnCompleteListener(task -> {
                    if (activity.isDestroyed() || activity.isFinishing()
                            || !user.getUid().equals(FirebaseAuth.getInstance().getUid())) return;
                    if (!task.isSuccessful()) {
                        Toast.makeText(activity, R.string.user_settings_load_failed,
                                Toast.LENGTH_LONG).show();
                        onFailure.run();
                        return;
                    }
                    Boolean completed = task.getResult().getBoolean("onboardingCompleted");
                    Class<?> destination = Boolean.TRUE.equals(completed)
                            ? MainActivity.class : OnboardingActivity.class;
                    openAndClear(activity, destination);
                });
    }

    public static void openAndClear(Activity activity, Class<?> destination) {
        Intent intent = new Intent(activity, destination);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        activity.startActivity(intent);
        activity.finish();
    }
}
