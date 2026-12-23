package jp.ac.meijou.android.a20260903teamwork;

import com.google.android.gms.tasks.Task;
import com.google.android.gms.tasks.TaskCompletionSource;
import com.google.android.gms.tasks.TaskExecutors;
import com.google.mlkit.nl.translate.Translator;

import java.util.ArrayDeque;
import java.util.concurrent.Executor;
import java.util.function.Supplier;

/**
 * ML Kit's native library aborts the app when two translators load for the first time at once.
 * Runs translations one by one until the first succeeds, then without waiting. Main thread only.
 */
final class TranslationGate {
    private static final class Shared {
        static final TranslationGate GATE = new TranslationGate(TaskExecutors.MAIN_THREAD);
    }

    private final Executor executor;
    private final ArrayDeque<Runnable> waiting = new ArrayDeque<>();
    private boolean ready, running;

    TranslationGate(Executor executor) { this.executor = executor; }

    /** Loads the translator with this text. Translate the remaining texts after it succeeds. */
    static Task<String> load(Translator translator, String text) {
        return Shared.GATE.run(() -> translator.translate(text));
    }

    /** Cancelling a load does not stop its native part, so close only between loads. */
    static void close(Translator translator) {
        Shared.GATE.whenIdle(translator::close);
    }

    <T> Task<T> run(Supplier<Task<T>> work) {
        TaskCompletionSource<T> result = new TaskCompletionSource<>();
        whenIdle(() -> start(work, result));
        return result.getTask();
    }

    void whenIdle(Runnable action) {
        if (ready || !running && waiting.isEmpty()) action.run();
        else waiting.add(action);
    }

    private <T> void start(Supplier<Task<T>> work, TaskCompletionSource<T> result) {
        Task<T> task;
        try {
            task = work.get();
        } catch (RuntimeException closed) {
            result.setException(closed);
            return;
        }
        running = true;
        task.addOnCompleteListener(executor, done -> {
            running = false;
            ready |= done.isSuccessful();
            if (done.isSuccessful()) result.setResult(done.getResult());
            else result.setException(done.getException() == null
                    ? new IllegalStateException("Translation cancelled") : done.getException());
            while (!waiting.isEmpty() && (ready || !running)) waiting.poll().run();
        });
    }
}
