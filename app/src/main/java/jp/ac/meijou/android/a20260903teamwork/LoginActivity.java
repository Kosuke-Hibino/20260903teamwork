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
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.google.firebase.auth.FirebaseAuth;

public final class LoginActivity extends AppCompatActivity {
    private EditText email, password;
    private TextView error;
    private Button submit;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        setContentView(R.layout.activity_login);
        email = findViewById(R.id.emailInput); password = findViewById(R.id.passwordInput);
        error = findViewById(R.id.errorText); submit = findViewById(R.id.submitButton);
        findViewById(R.id.backButton).setOnClickListener(v -> finish());
        findViewById(R.id.toSignUpButton).setOnClickListener(v -> startActivity(new Intent(this, SignUpActivity.class)));
        findViewById(R.id.forgotPasswordButton).setOnClickListener(v -> resetPassword());
        submit.setOnClickListener(v -> login());
    }

    private void login() {
        String emailValue = email.getText().toString().trim(), passwordValue = password.getText().toString();
        hideError();
        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) { showError("正しいメールアドレスを入力してください。"); return; }
        if (TextUtils.isEmpty(passwordValue)) { showError("パスワードを入力してください。"); return; }
        setLoading(true);
        FirebaseAuth.getInstance().signInWithEmailAndPassword(emailValue, passwordValue).addOnCompleteListener(task -> {
            setLoading(false);
            if (task.isSuccessful()) AuthFlowRouter.route(this, () -> setLoading(false));
            else showError(AuthErrors.message(task.getException()));
        });
    }

    private void resetPassword() {
        String emailValue = email.getText().toString().trim();
        if (!Patterns.EMAIL_ADDRESS.matcher(emailValue).matches()) { showError("先にメールアドレスを入力してください。"); return; }
        new AlertDialog.Builder(this).setTitle("パスワードを再設定")
                .setMessage(emailValue + " に再設定メールを送信します。")
                .setNegativeButton("キャンセル", null)
                .setPositiveButton("送信", (dialog, which) -> FirebaseAuth.getInstance().sendPasswordResetEmail(emailValue)
                        .addOnCompleteListener(task -> {
                            if (task.isSuccessful()) Toast.makeText(this, "再設定メールを送信しました", Toast.LENGTH_LONG).show();
                            else showError(AuthErrors.message(task.getException()));
                        })).show();
    }

    private void setLoading(boolean loading) { submit.setEnabled(!loading); submit.setText(loading ? "ログイン中…" : "ログイン"); }
    private void hideError() { error.setVisibility(View.GONE); }
    private void showError(String message) { error.setText(message); error.setVisibility(View.VISIBLE); }
}
