package jp.ac.meijou.android.a20260903teamwork;

import static org.junit.Assert.assertEquals;

import android.view.ViewGroup;
import android.widget.TextView;

import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

@RunWith(AndroidJUnit4.class)
public class CreatePostStateTest {
    private static TextView field(CreatePostActivity screen, int container, int row, int id) {
        return ((ViewGroup) screen.findViewById(container)).getChildAt(row).findViewById(id);
    }

    @Test public void rowsKeepTheirOwnTextWhenTheScreenIsRecreated() {
        try (var scenario = ActivityScenario.launch(CreatePostActivity.class)) {
            scenario.onActivity(screen -> {
                screen.findViewById(R.id.add_ingredient_button).performClick();
                screen.findViewById(R.id.add_step_button).performClick();
                ((TextView) screen.findViewById(R.id.title_input)).setText("スープ");
                for (int i = 0; i < 3; i++) {
                    field(screen, R.id.ingredients_container, i, R.id.ingredient_name).setText("材料" + i);
                    field(screen, R.id.ingredients_container, i, R.id.ingredient_amount).setText(i + "個");
                }
                for (int i = 0; i < 2; i++) field(screen, R.id.steps_container, i, R.id.step_body).setText("手順" + i);
            });
            scenario.recreate();
            scenario.onActivity(screen -> {
                assertEquals("スープ", ((TextView) screen.findViewById(R.id.title_input)).getText().toString());
                assertEquals(3, ((ViewGroup) screen.findViewById(R.id.ingredients_container)).getChildCount());
                assertEquals(2, ((ViewGroup) screen.findViewById(R.id.steps_container)).getChildCount());
                for (int i = 0; i < 3; i++) {
                    assertEquals("材料" + i, field(screen, R.id.ingredients_container, i, R.id.ingredient_name).getText().toString());
                    assertEquals(i + "個", field(screen, R.id.ingredients_container, i, R.id.ingredient_amount).getText().toString());
                }
                for (int i = 0; i < 2; i++) {
                    assertEquals("手順" + i, field(screen, R.id.steps_container, i, R.id.step_body).getText().toString());
                }
            });
        }
    }
}
