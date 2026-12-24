package jp.ac.meijou.android.a20260903teamwork;

import android.app.Activity;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Toast;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.core.os.LocaleListCompat;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivitySettingsBinding;

public final class SettingsActivity extends AppCompatActivity {
    private ActivitySettingsBinding binding;

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        binding = ActivitySettingsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        binding.back.setOnClickListener(v -> finish());

        var locales = AppCompatDelegate.getApplicationLocales();
        int selected = locales.isEmpty() ? 0 : "en".equals(locales.get(0).getLanguage()) ? 2 : 1;
        String[] names = {getString(R.string.settings_system), "日本語", "English"};
        binding.languageValue.setText(names[selected]);
        binding.language.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_language)
                .setSingleChoiceItems(names, selected, (dialog, index) -> {
                    dialog.dismiss();
                    AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(
                            index == 0 ? "" : index == 1 ? "ja" : "en"));
                }).setNegativeButton(android.R.string.cancel, null).show());

        String[] themes = {getString(R.string.settings_system), getString(R.string.theme_light),
                getString(R.string.theme_dark)};
        binding.themeValue.setText(themes[AppTheme.selected(this)]);
        binding.theme.setOnClickListener(v -> new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.settings_theme)
                .setSingleChoiceItems(themes, AppTheme.selected(this), (dialog, index) -> {
                    dialog.dismiss();
                    binding.themeValue.setText(themes[index]);
                    AppTheme.select(this, AppTheme.MODES[index]);
                }).setNegativeButton(android.R.string.cancel, null).show());

        binding.translate.setChecked(PostTranslation.enabled(this));
        binding.translate.setOnCheckedChangeListener((button, enabled) ->
                PostTranslation.setEnabled(this, enabled));
        binding.terms.setOnClickListener(v -> showTerms(this));
        binding.privacy.setOnClickListener(v -> showPrivacy(this));
        binding.deleteAccount.setOnClickListener(v -> startActivity(new Intent(this, DeleteAccountActivity.class)));
    }

    @Override protected void onResume() {
        super.onResume();
        var user = FirebaseAuth.getInstance().getCurrentUser();
        String email = user == null ? null : user.getEmail();
        binding.account.setVisibility(email == null ? View.GONE : View.VISIBLE);
        binding.email.setText(email);
        binding.password.setOnClickListener(v -> resetPassword(email));
        binding.deleteAccount.setVisibility(user == null ? View.GONE : View.VISIBLE);
        binding.session.setText(user == null ? R.string.login : R.string.logout);
        binding.session.setOnClickListener(v -> {
            if (user == null) startActivity(new Intent(this, LoginActivity.class));
            else confirmLogout(this);
        });
    }

    static void showTerms(Activity activity) {
        info(activity, R.string.settings_terms, activity.getString(R.string.settings_terms_info));
    }

    static void showPrivacy(Activity activity) {
        info(activity, R.string.settings_privacy, activity.getString(R.string.settings_privacy_info));
    }

    private static void info(Activity activity, int title, String body) {
        var text = new android.text.SpannableString(body);
        android.text.util.Linkify.addLinks(text, android.text.util.Linkify.WEB_URLS);
        android.widget.TextView message = new MaterialAlertDialogBuilder(activity).setTitle(title).setMessage(text)
                .setPositiveButton(android.R.string.ok, null).show().findViewById(android.R.id.message);
        if (message != null) message.setMovementMethod(android.text.method.LinkMovementMethod.getInstance());
    }

    private void resetPassword(String email) {
        if (email == null) return;
        new MaterialAlertDialogBuilder(this).setTitle(R.string.settings_password)
                .setMessage(getString(R.string.settings_confirm, email))
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.settings_send, (dialog, which) -> {
                    binding.password.setEnabled(false);
                    FirebaseAuth.getInstance().sendPasswordResetEmail(email).addOnCompleteListener(task -> {
                        if (isDestroyed() || isFinishing()) return;
                        binding.password.setEnabled(true);
                        Toast.makeText(this, task.isSuccessful() ? R.string.settings_sent
                                : R.string.settings_failed, Toast.LENGTH_LONG).show();
                    });
                }).show();
    }

    static void confirmLogout(Activity activity) {
        new MaterialAlertDialogBuilder(activity).setTitle(R.string.profile_logout_prompt)
                .setMessage(R.string.settings_logout_note)
                .setNegativeButton(android.R.string.cancel, null)
                .setPositiveButton(R.string.logout, (dialog, which) -> {
                    FirebaseAuth.getInstance().signOut();
                    AuthFlowRouter.openAndClear(activity, MainActivity.class);
                }).show();
    }
}
