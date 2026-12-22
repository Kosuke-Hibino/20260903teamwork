package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public final class SignUpActivity extends AppCompatActivity {
    private EditText email, password;
    private CheckBox terms;
    private TextView error;
    private Button submit;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_sign_up);
        ScreenInsets.apply(this);
        email = findViewById(R.id.emailInput);
        password = findViewById(R.id.passwordInput); terms = findViewById(R.id.termsCheck);
        error = findViewById(R.id.errorText); submit = findViewById(R.id.submitButton);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.toLoginButton).setOnClickListener(v -> startActivity(new Intent(this, LoginActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)));
        findViewById(R.id.readTerms).setOnClickListener(v -> SettingsActivity.showTerms(this));
        findViewById(R.id.readPrivacy).setOnClickListener(v -> SettingsActivity.showPrivacy(this));
        submit.setOnClickListener(v -> signUp());
    }

    private void signUp() {
        String emailValue = email.getText().toString().trim(), passwordValue = password.getText().toString();
        hideError();
        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) { showError(getString(R.string.msg_invalid_email)); return; }
        if (passwordValue.length() < 8) { showError(getString(R.string.msg_short_password)); return; }
        if (!terms.isChecked()) { showError(getString(R.string.msg_agree)); return; }
        setLoading(true);
        FirebaseAuth.getInstance().createUserWithEmailAndPassword(emailValue, passwordValue).addOnCompleteListener(task -> {
            if (!task.isSuccessful()) { setLoading(false); showError(AuthErrors.message(this, task.getException())); return; }
            // A new email account has no profile yet.
            if (!isDestroyed() && !isFinishing()) AuthFlowRouter.openAndClear(this, OnboardingActivity.class);
        });
    }

    private void setLoading(boolean loading) { submit.setEnabled(!loading); submit.setText(loading ? getString(R.string.msg_registering) : getString(R.string.create_account)); }
    private void hideError() { error.setVisibility(View.GONE); }
    private void showError(String message) { error.setText(message); error.setVisibility(View.VISIBLE); }
}
