package jp.ac.meijou.android.a20260903teamwork;

import android.os.Bundle;
import android.content.Intent;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_ITEM = "selected_navigation_item";

    private ActivityMainBinding binding;
    private int selectedItemId = R.id.navigation_home;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ViewCompat.setOnApplyWindowInsetsListener(binding.mainRoot, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            binding.mainContent.setPadding(bars.left, bars.top, bars.right, Math.max(0, insets.getInsets(WindowInsetsCompat.Type.ime()).bottom - bars.bottom));
            binding.bottomNavigation.setPadding(bars.left, 0, bars.right, bars.bottom);
            return insets;
        });

        if (savedInstanceState != null) {
            selectedItemId = savedInstanceState.getInt(
                    STATE_SELECTED_ITEM, R.id.navigation_home);
        }

        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            showDestination(item.getItemId());
            return true;
        });
        binding.bottomNavigation.setOnItemReselectedListener(item -> {
            if (item.getItemId() == R.id.navigation_home) showDestination(R.id.navigation_home);
        });
        binding.createFab.setOnClickListener(view ->
                startActivity(new Intent(this, CreatePostActivity.class)));
        if (selectedItemId == R.id.navigation_create) selectedItemId = R.id.navigation_home;
        binding.bottomNavigation.setSelectedItemId(selectedItemId);

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                            getSupportFragmentManager().popBackStack();
                        } else if (selectedItemId != R.id.navigation_home) {
                            selectTab(R.id.navigation_home);
                        } else {
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                });
    }

    public void selectTab(int itemId) {
        binding.bottomNavigation.setSelectedItemId(itemId);
    }

    private void showDestination(int itemId) {
        selectedItemId = itemId;
        Fragment fragment;
        if (itemId == R.id.navigation_explore) {
            fragment = HomeFragment.search();
        } else if (itemId == R.id.navigation_favorites) {
            fragment = new FavoritesFragment();
        } else if (itemId == R.id.navigation_profile) {
            fragment = new ProfileFragment();
        } else {
            fragment = new HomeFragment();
        }

        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.main_content, fragment, String.valueOf(itemId))
                .commit();
    }

}
