package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public final class LoginActivity extends AppCompatActivity {
    private EditText email, password;
    private TextView error;
    private Button submit;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_login);
        ScreenInsets.apply(this);
        email = findViewById(R.id.emailInput); password = findViewById(R.id.passwordInput);
        error = findViewById(R.id.errorText); submit = findViewById(R.id.submitButton);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.toSignUpButton).setOnClickListener(v -> startActivity(new Intent(this, SignUpActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)));
        findViewById(R.id.forgotPasswordButton).setOnClickListener(v -> resetPassword());
        submit.setOnClickListener(v -> login());
        password.setOnEditorActionListener((v, action, event) -> {
            if (action != android.view.inputmethod.EditorInfo.IME_ACTION_DONE) return false;
            if (submit.isEnabled()) login();
            return true;
        });
    }

    private void login() {
        String emailValue = email.getText().toString().trim(), passwordValue = password.getText().toString();
        hideError();
        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) { showError(getString(R.string.msg_invalid_email)); return; }
        if (TextUtils.isEmpty(passwordValue)) { showError(getString(R.string.msg_need_password)); return; }
        setLoading(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(emailValue, passwordValue).addOnCompleteListener(task -> {
            if (isDestroyed() || isFinishing()) return;
            if (task.isSuccessful()) {
                AuthFlowRouter.route(this, () -> AuthFlowRouter.openAndClear(this, MainActivity.class));
            } else {
                setLoading(false);
                showError(AuthErrors.message(this, task.getException()));
            }
        });
    }

    private void resetPassword() {
        String emailValue = email.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) { showError(getString(R.string.msg_email_first)); return; }
        new MaterialAlertDialogBuilder(this).setTitle(getString(R.string.settings_password))
                .setMessage(getString(R.string.settings_confirm, emailValue))
                .setNegativeButton(getString(R.string.cancel), null)
                .setPositiveButton(getString(R.string.settings_send), (dialog, which) -> FirebaseAuth.getInstance().sendPasswordResetEmail(emailValue)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) Toast.makeText(this, getString(R.string.settings_sent), Toast.LENGTH_LONG).show();
                            else showError(AuthErrors.message(this, task.getException()));
                        })).show();
    }

    private void setLoading(boolean loading) { submit.setEnabled(!loading); submit.setText(loading ? getString(R.string.msg_logging_in) : getString(R.string.login)); }
    private void hideError() { error.setVisibility(View.GONE); }
    private void showError(String message) { error.setText(message); error.setVisibility(View.VISIBLE); }
}
