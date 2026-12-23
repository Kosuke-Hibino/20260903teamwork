package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.SharedPreferences;
import android.widget.TextView;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.TranslatorOptions;
import java.util.ArrayList;
import java.util.List;

// One binding per card, recipe or bio. Rebinding a recycled row invalidates its old result.
final class PostTranslation implements ScreenTranslation.Item {
    private record Field(TextView view, String source, String prefix, String suffix) {}

    private final List<Field> fields = new ArrayList<>();
    private final TranslationBar bar;
    private List<String> translated;
    private boolean started;

    private static SharedPreferences preferences(Context context) {
        return context.getSharedPreferences("display", Context.MODE_PRIVATE);
    }

    static boolean enabled(Context context) {
        return preferences(context).getBoolean("translate", false);
    }

    static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean("translate", enabled).apply();
    }

    PostTranslation(TranslationBar bar) {
        this.bar = bar;
    }

    PostTranslation add(TextView view) {
        return add(view, view.getText().toString(), "", "");
    }

    PostTranslation add(TextView view, String source, String prefix, String suffix) {
        // Clear the previous binding even when a recycled row now contains an empty string.
        view.setTag(R.id.translation_bar, this);
        if (!source.isBlank()) fields.add(new Field(view, source, prefix, suffix));
        return this;
    }

    void start() {
        if (!fields.isEmpty()) bar.register(this);
    }

    @Override public void render() {
        if (!bar.translating() || translated != null) {
            for (int i = 0; i < fields.size(); i++) {
                Field field = fields.get(i);
                String value = bar.translating() ? translated.get(i) : field.source();
                String text = field.prefix() + value + field.suffix();
                if (!text.contentEquals(field.view().getText())) field.view().setText(text);
            }
            return;
        }
        if (started) return;
        started = true;
        String language = bar.getResources().getConfiguration().getLocales().get(0).getLanguage();
        String target = "en".equals(language) ? "en" : "ja";
        StringBuilder sample = new StringBuilder();
        for (var field : fields) sample.append(field.source()).append(' ');
        var detector = LanguageIdentification.getClient();
        detector.identifyLanguage(sample.toString()).addOnCompleteListener(result -> {
            detector.close();
            if (!current()) return;
            if (!result.isSuccessful() || !bar.translating()) {
                started = false;
                return;
            }
            String source = TranslateLanguage.fromLanguageTag(result.getResult());
            if (source == null || source.equals(target)) return;
            translate(source, target);
        });
    }

    @Override public boolean current() {
        for (Field field : fields) {
            if (field.view().getTag(R.id.translation_bar) != this) return false;
        }
        return true;
    }

    private void translate(String source, String target) {
        var translator = Translation.getClient(new TranslatorOptions.Builder()
                .setSourceLanguage(source).setTargetLanguage(target).build());
        translator.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build())
                .addOnCompleteListener(download -> {
                    if (!download.isSuccessful() || !current() || !bar.translating()) {
                        started = false;
                        translator.close();
                        return;
                    }
                    TranslationGate.load(translator, fields.get(0).source()).onSuccessTask(first -> {
                        var tasks = new ArrayList<com.google.android.gms.tasks.Task<String>>();
                        for (var field : fields) tasks.add(translator.translate(field.source()));
                        return Tasks.<String>whenAllSuccess(tasks);
                    }).addOnCompleteListener(result -> {
                        translator.close();
                        if (!current()) return;
                        if (!result.isSuccessful()) { started = false; return; }
                        translated = result.getResult();
                        render();
                    });
                });
    }
}
