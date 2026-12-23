package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.content.SharedPreferences;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.Tasks;
import com.google.mlkit.common.model.DownloadConditions;
import com.google.mlkit.nl.languageid.LanguageIdentification;
import com.google.mlkit.nl.languageid.LanguageIdentifier;
import com.google.mlkit.nl.translate.TranslateLanguage;
import com.google.mlkit.nl.translate.Translation;
import com.google.mlkit.nl.translate.Translator;
import com.google.mlkit.nl.translate.TranslatorOptions;

import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

/** Adds on-device translations of dish names and ingredients to posts for searching. Main thread only. */
final class SearchTranslations {
    enum Status { READY, TRANSLATING, UNAVAILABLE }

    private static final int MAX_SAVED = 1000;
    private final SharedPreferences store;
    private final String target;
    private final Runnable onChange;
    private final LanguageIdentifier detector = LanguageIdentification.getClient();
    private final Map<String, Channel> channels = new HashMap<>();
    private final Set<FoodPostSummary> seen = new HashSet<>();
    private final Set<FoodPostSummary> waiting = new HashSet<>();
    private final Set<FoodPostSummary> failed = new HashSet<>();
    private boolean closed;

    SearchTranslations(Context context, String target, Runnable onChange) {
        store = context.getSharedPreferences("search_translations." + target, Context.MODE_PRIVATE);
        this.target = target;
        this.onChange = onChange;
    }

    /** Saved translations are applied before this returns. The rest arrive through onChange. */
    void request(List<FoodPostSummary> posts) {
        for (FoodPostSummary post : posts) {
            if (!post.hasRecipe || !seen.add(post)) continue;
            List<String> saved = read(post);
            if (saved != null) {
                post.translations = saved;
                continue;
            }
            waiting.add(post);
            identify(post);
        }
    }

    Status status() {
        if (!waiting.isEmpty()) return Status.TRANSLATING;
        return failed.isEmpty() ? Status.READY : Status.UNAVAILABLE;
    }

    /** Failures are retried only on a new search, never from onChange. */
    void retryFailed() {
        seen.removeAll(failed);
        failed.clear();
    }

    void reset() {
        seen.clear();
        waiting.clear();
        failed.clear();
        for (Channel channel : channels.values()) channel.queue.clear();
    }

    void close() {
        closed = true;
        reset();
        detector.close();
        for (Channel channel : channels.values()) TranslationGate.close(channel.translator);
    }

    private static List<String> source(FoodPostSummary post) {
        List<String> fields = new ArrayList<>();
        if (!post.title.isBlank()) fields.add(post.title);
        fields.addAll(post.ingredientNames);
        return fields;
    }

    private void identify(FoodPostSummary post) {
        // The description improves detection because dish names alone are very short.
        String sample = String.join(" ", source(post)) + " " + post.story;
        detector.identifyLanguage(sample).addOnCompleteListener(task -> {
            if (!waiting.contains(post)) return;
            if (!task.isSuccessful()) {
                fail(post);
                return;
            }
            String language = language(task.getResult(), sample);
            if (language == null || language.equals(target)) finish(post, List.of());
            else channels.computeIfAbsent(language, Channel::new).add(post);
        });
    }

    /** Treats undetected or romanized Latin text as English, e.g. "Pad Thai". */
    static String language(String tag, String sample) {
        if (tag.endsWith("-Latn")) return TranslateLanguage.ENGLISH;
        if ("und".equals(tag)) return sample.matches("\\p{ASCII}*") ? TranslateLanguage.ENGLISH : null;
        return TranslateLanguage.fromLanguageTag(tag);
    }

    private void finish(FoodPostSummary post, List<String> translations) {
        save(post, translations);
        if (!waiting.remove(post)) return;
        post.translations = translations;
        onChange.run();
    }

    private void fail(FoodPostSummary post) {
        if (!waiting.remove(post)) return;
        failed.add(post);
        onChange.run();
    }

    /** Returns null when nothing is saved or the original text has been edited since. */
    private List<String> read(FoodPostSummary post) {
        String saved = store.getString(post.id, null);
        if (saved == null) return null;
        try {
            JSONObject entry = new JSONObject(saved);
            if (!new JSONArray(source(post)).toString().equals(entry.getString("source"))) return null;
            JSONArray values = entry.getJSONArray("translations");
            List<String> result = new ArrayList<>();
            for (int i = 0; i < values.length(); i++) result.add(values.getString(i));
            return result;
        } catch (JSONException invalid) {
            return null;
        }
    }

    private void save(FoodPostSummary post, List<String> translations) {
        try {
            String entry = new JSONObject().put("source", new JSONArray(source(post)).toString())
                    .put("translations", new JSONArray(translations)).toString();
            var editor = store.edit();
            if (store.getAll().size() >= MAX_SAVED) editor.clear();
            editor.putString(post.id, entry).apply();
        } catch (JSONException impossible) {
            throw new IllegalStateException(impossible);
        }
    }

    /** One queue per source language, so waiting for one download does not block the others. */
    private final class Channel {
        final Translator translator;
        final ArrayDeque<FoodPostSummary> queue = new ArrayDeque<>();
        private Task<Void> model;
        private boolean running;

        Channel(String language) {
            translator = Translation.getClient(new TranslatorOptions.Builder()
                    .setSourceLanguage(language).setTargetLanguage(target).build());
        }

        void add(FoodPostSummary post) {
            queue.add(post);
            next();
        }

        private void next() {
            if (closed || running || queue.isEmpty()) return;
            running = true;
            if (model == null) {
                model = translator.downloadModelIfNeeded(new DownloadConditions.Builder().requireWifi().build());
            }
            model.addOnCompleteListener(download -> {
                if (closed) return;
                if (download.isSuccessful()) {
                    translateNext();
                    return;
                }
                model = null;
                running = false;
                List<FoodPostSummary> unavailable = new ArrayList<>(queue);
                queue.clear();
                for (FoodPostSummary post : unavailable) fail(post);
            });
        }

        private void translateNext() {
            FoodPostSummary post = queue.poll();
            if (post == null) {
                running = false;
                return;
            }
            List<String> fields = source(post);
            TranslationGate.load(translator, fields.isEmpty() ? "" : fields.get(0)).onSuccessTask(first -> {
                List<Task<String>> tasks = new ArrayList<>();
                for (String field : fields) tasks.add(translator.translate(field));
                return Tasks.<String>whenAllSuccess(tasks);
            }).addOnCompleteListener(result -> {
                if (closed) return;
                running = false;
                if (result.isSuccessful()) finish(post, result.getResult());
                else fail(post);
                next();
            });
        }
    }
}
