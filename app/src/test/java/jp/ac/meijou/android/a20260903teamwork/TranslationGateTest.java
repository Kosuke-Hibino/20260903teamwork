package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.android.gms.tasks.TaskCompletionSource;

import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

public class TranslationGateTest {
    private final TranslationGate gate = new TranslationGate(Runnable::run);
    private final List<TaskCompletionSource<String>> started = new ArrayList<>();

    private com.google.android.gms.tasks.Task<String> request() {
        return gate.run(() -> {
            TaskCompletionSource<String> source = new TaskCompletionSource<>();
            started.add(source);
            return source.getTask();
        });
    }

    @Test public void othersWaitForTheFirstThenRunTogether() {
        var first = request();
        request();
        request();
        assertEquals(1, started.size());
        started.get(0).setResult("訳");
        assertEquals("訳", first.getResult());
        assertEquals(3, started.size());
        request();
        assertEquals(4, started.size());
    }

    @Test public void aFailureStartsOnlyTheNextOne() {
        var first = request();
        request();
        request();
        started.get(0).setException(new IllegalStateException());
        assertFalse(first.isSuccessful());
        assertEquals(2, started.size());
    }

    @Test public void closingWaitsForTheRunningLoad() {
        boolean[] closed = {false};
        request();
        gate.whenIdle(() -> closed[0] = true);
        assertFalse(closed[0]);
        started.get(0).setException(new IllegalStateException());
        assertTrue(closed[0]);
    }

    @Test public void aClosedTranslatorDoesNotBlockTheQueue() {
        request();
        var broken = gate.<String>run(() -> { throw new IllegalStateException("closed"); });
        request();
        started.get(0).setException(new IllegalStateException());
        assertTrue(broken.isComplete());
        assertEquals(2, started.size());
    }
}
