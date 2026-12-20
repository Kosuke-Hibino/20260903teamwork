package jp.ac.meijou.android.a20260903teamwork;

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

final class AuthErrors {
    private AuthErrors() {}
    static String message(Exception error) {
        if (error instanceof FirebaseAuthInvalidCredentialsException) return "メールアドレスまたはパスワードを確認してください。";
        if (error instanceof FirebaseAuthInvalidUserException) return "このメールアドレスのアカウントが見つかりません。";
        if (error instanceof FirebaseAuthUserCollisionException) return "このメールアドレスはすでに登録されています。";
        return "通信に失敗しました。接続を確認して、もう一度お試しください。";
    }
}
