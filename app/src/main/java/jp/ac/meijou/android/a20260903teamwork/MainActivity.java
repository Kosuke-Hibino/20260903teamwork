package jp.ac.meijou.android.a20260903teamwork;

import android.os.Bundle;
import android.content.Intent;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityMainBinding;

public class MainActivity extends AppCompatActivity {

    private static final String STATE_SELECTED_ITEM = "selected_navigation_item";

    private ActivityMainBinding binding;
    private int selectedItemId = R.id.navigation_explore;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityMainBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        ScreenInsets.apply(this);
        // The middle action opens an editor; the selected destination remains unchanged.
        binding.bottomNavigation.setItemIconTintList(null);
        binding.bottomNavigation.setOnItemSelectedListener(item -> {
            if (item.getItemId() == R.id.navigation_create) {
                if (com.google.firebase.auth.FirebaseAuth.getInstance().getCurrentUser() == null) {
                    GuestGate.openLogin(this);
                } else {
                    startActivity(new Intent(this, CreatePostActivity.class));
                }
                return false;
            }
            showDestination(item.getItemId());
            return true;
        });
        binding.bottomNavigation.setOnItemReselectedListener(item -> {});
        if (savedInstanceState == null) {
            showDestination(R.id.navigation_explore);
        } else {
            selectedItemId = savedInstanceState.getInt(STATE_SELECTED_ITEM, R.id.navigation_explore);
        }

        getOnBackPressedDispatcher().addCallback(this,
                new androidx.activity.OnBackPressedCallback(true) {
                    @Override
                    public void handleOnBackPressed() {
                        if (getSupportFragmentManager().getBackStackEntryCount() > 0) {
                            getSupportFragmentManager().popBackStack();
                        } else if (selectedItemId != R.id.navigation_explore) {
                            selectTab(R.id.navigation_explore);
                        } else {
                            setEnabled(false);
                            getOnBackPressedDispatcher().onBackPressed();
                        }
                    }
                });
    }

    void setBottomNavigationVisible(boolean visible) {
        binding.bottomNavigation.setVisibility(visible ? android.view.View.VISIBLE : android.view.View.GONE);
    }

    public void selectTab(int itemId) {
        binding.bottomNavigation.setSelectedItemId(itemId);
    }

    @Override protected void onSaveInstanceState(Bundle outState) {
        outState.putInt(STATE_SELECTED_ITEM, selectedItemId);
        super.onSaveInstanceState(outState);
    }

    private void showDestination(int itemId) {
        selectedItemId = itemId;
        Fragment fragment = itemId == R.id.navigation_profile
                ? new ProfileFragment() : HomeFragment.search();
        getSupportFragmentManager().beginTransaction()
                .setReorderingAllowed(true)
                .replace(R.id.main_content, fragment, String.valueOf(itemId))
                .commit();
    }
}
