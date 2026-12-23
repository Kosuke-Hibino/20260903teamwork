package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeNotNull;

import android.app.Activity;
import android.app.Instrumentation;
import android.content.Intent;
import android.view.View;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.google.firebase.auth.FirebaseAuth;

import org.junit.Test;
import org.junit.runner.RunWith;

/** Never presses save, so nothing is written to Firebase. */
@RunWith(AndroidJUnit4.class)
public class ProfileStateTest {
    private static <T extends Activity> void pickFrance(ActivityScenario<T> scenario, int field) {
        var device = InstrumentationRegistry.getInstrumentation();
        var picked = new Instrumentation.ActivityResult(Activity.RESULT_OK,
                new Intent().putExtra("country_code", "FR"));
        var monitor = device.addMonitor(CountryPickerActivity.class.getName(), picked, true);
        scenario.onActivity(screen -> screen.findViewById(field).performClick());
        device.waitForIdleSync();
        device.removeMonitor(monitor);
        assertEquals(1, monitor.getHits());
        assertCountry(scenario, field);
    }

    private static <T extends Activity> void assertCountry(ActivityScenario<T> scenario, int field) {
        scenario.onActivity(screen -> {
            String shown = ((TextView) screen.findViewById(field)).getText().toString();
            assertTrue(shown, shown.contains("フランス") || shown.contains("France"));
        });
    }

    @Test public void setupKeepsTheCountryWhenTheScreenIsRecreated() {
        try (var scenario = ActivityScenario.launch(OnboardingActivity.class)) {
            pickFrance(scenario, R.id.countrySelect);
            scenario.recreate();
            assertCountry(scenario, R.id.countrySelect);
        }
    }

    /** Skipped when nobody is signed in on the device. */
    @Test public void editorKeepsUnsavedTextWhenTheScreenIsRecreated() throws Exception {
        assumeNotNull(FirebaseAuth.getInstance().getCurrentUser());
        try (var scenario = ActivityScenario.launch(EditProfileActivity.class)) {
            waitForProfile(scenario);
            scenario.onActivity(screen ->
                    ((TextView) screen.findViewById(R.id.edit_bio)).setText("保存前の文章"));
            pickFrance(scenario, R.id.edit_residence_country);
            scenario.recreate();
            // Long enough for a wrongly repeated load to overwrite the text.
            Thread.sleep(3000);
            waitForProfile(scenario);
            scenario.onActivity(screen -> assertEquals("保存前の文章",
                    ((TextView) screen.findViewById(R.id.edit_bio)).getText().toString()));
            assertCountry(scenario, R.id.edit_residence_country);
        }
    }

    private static void waitForProfile(ActivityScenario<EditProfileActivity> scenario) throws Exception {
        boolean[] ready = {false};
        for (int i = 0; i < 60 && !ready[0]; i++) {
            Thread.sleep(250);
            scenario.onActivity(screen ->
                    ready[0] = screen.findViewById(R.id.edit_profile_loading).getVisibility() != View.VISIBLE);
        }
        assertTrue("Profile did not load", ready[0]);
    }
}
