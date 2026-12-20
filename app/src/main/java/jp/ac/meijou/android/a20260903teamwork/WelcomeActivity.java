package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public final class WelcomeActivity extends AppCompatActivity {
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        if (FirebaseAuth.getInstance().getCurrentUser() != null) {
            AuthFlowRouter.route(this, () -> {});
            return;
        }
        setContentView(R.layout.activity_welcome);
        findViewById(R.id.signUpButton).setOnClickListener(v -> startActivity(new Intent(this, SignUpActivity.class)));
        findViewById(R.id.loginButton).setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class)));
    }
}
