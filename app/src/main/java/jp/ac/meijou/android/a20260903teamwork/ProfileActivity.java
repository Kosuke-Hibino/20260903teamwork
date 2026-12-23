package jp.ac.meijou.android.a20260903teamwork;

import android.os.Bundle;
import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityProfileBinding;

public class ProfileActivity extends AppCompatActivity {
    public static final String EXTRA_USER_ID = "user_id";
    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        EdgeToEdge.enable(this);
        ActivityProfileBinding binding = ActivityProfileBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        ScreenInsets.apply(this);
        binding.profileBackButton.setOnClickListener(view -> finish());
        String userId = getIntent().getStringExtra(EXTRA_USER_ID);
        if (userId == null || userId.isBlank()) { finish(); return; }
        if (state == null) getSupportFragmentManager().beginTransaction()
                .replace(R.id.profile_fragment_container, ProfileFragment.newInstance(userId)).commit();
    }
}
