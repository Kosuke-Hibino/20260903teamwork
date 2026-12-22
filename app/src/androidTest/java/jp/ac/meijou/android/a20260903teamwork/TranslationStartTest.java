package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.assertFalse;
import static org.junit.Assume.assumeTrue;

import android.util.Log;

import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.RemoteModelManager;
import com.google.mlkit.nl.translate.TranslateRemoteModel;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;

/** Run alone in a new process: only the first load of the native library can crash. */
@RunWith(AndroidJUnit4.class)
public class TranslationStartTest {
    @Test public void translatorsCanStartTogether() throws Exception {
        // "raw" skips the gate to reproduce the crash.
        boolean raw = "true".equals(InstrumentationRegistry.getArguments().getString("raw"));
        Set<String> languages = new TreeSet<>();
        for (var model : Tasks.await(RemoteModelManager.getInstance()
                .getDownloadedModels(TranslateRemoteModel.class), 10, TimeUnit.SECONDS)) {
            languages.add(model.getLanguage());
        }
        assumeTrue("Needs two languages on the device: " + languages, languages.size() > 1);
        Log.i("TranslationStartTest", "languages=" + languages);
        List<Translator> translators = new ArrayList<>();
        for (String source : languages) for (String target : languages) {
            if (!source.equals(target)) translators.add(Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(source).setTargetLanguage(target).build()));
        }
        List<Task<String>> results = new ArrayList<>();
        InstrumentationRegistry.getInstrumentation().runOnMainSync(() -> {
            for (Translator translator : translators) {
                results.add(raw ? translator.translate("soup") : TranslationGate.load(translator, "soup"));
            }
        });
        for (Task<String> result : results) assertFalse(Tasks.await(result, 30, TimeUnit.SECONDS).isBlank());
        for (Translator translator : translators) translator.close();
    }
}
