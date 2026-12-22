package jp.ac.meijou.android.a20260903teamwork;

import com.google.firebase.auth.FirebaseAuthInvalidCredentialsException;
import com.google.firebase.auth.FirebaseAuthInvalidUserException;
import com.google.firebase.auth.FirebaseAuthUserCollisionException;

final class AuthErrors {
    private AuthErrors() {}
    static String message(android.content.Context context, Exception error) {
        if (error instanceof FirebaseAuthInvalidCredentialsException) return context.getString(R.string.msg_credentials);
        if (error instanceof FirebaseAuthInvalidUserException) return context.getString(R.string.msg_unknown_email);
        if (error instanceof FirebaseAuthUserCollisionException) return context.getString(R.string.msg_taken);
        return context.getString(R.string.home_error_message);
    }
}
