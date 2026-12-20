package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.GridLayoutManager;
import com.bumptech.glide.Glide;
import com.bumptech.glide.load.engine.DiskCacheStrategy;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import java.util.List;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.data.BlockRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import android.widget.Toast;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentProfileBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class ProfileFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private FragmentProfileBinding binding;
    private final UserRepository userRepository = new UserRepository();
    private final PostRepository postRepository = new PostRepository();
    private PostAdapter adapter;
    private String userId;
    private String currentUserId;
    private final BlockRepository blockRepository = new BlockRepository();
    private boolean blocked;
    private boolean ownProfile;

    public static ProfileFragment newInstance(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle arguments = new Bundle();
        arguments.putString(ARG_USER_ID, userId);
        fragment.setArguments(arguments);
        return fragment;
    }

    @Nullable @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle state) {
        binding = FragmentProfileBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        FirebaseUser currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthFlowRouter.openAndClear(requireActivity(), WelcomeActivity.class);
            return;
        }
        currentUserId = currentUser.getUid();
        userId = getArguments() == null ? currentUser.getUid()
                : getArguments().getString(ARG_USER_ID, currentUser.getUid());
        ownProfile = currentUser.getUid().equals(userId);
        binding.profileActions.setVisibility(ownProfile ? View.VISIBLE : View.GONE);
        binding.logoutButton.setVisibility(ownProfile ? View.VISIBLE : View.GONE);
        binding.profileSafetyActions.setVisibility(ownProfile ? View.GONE : View.VISIBLE);
        adapter = new PostAdapter(userRepository, this::openPost);
        binding.profilePostList.setLayoutManager(new GridLayoutManager(requireContext(), 2));
        binding.profilePostList.setAdapter(adapter);
        binding.editProfileButton.setOnClickListener(clicked ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        binding.logoutButton.setOnClickListener(clicked -> {
            FirebaseAuth.getInstance().signOut();
            AuthFlowRouter.openAndClear(requireActivity(), WelcomeActivity.class);
        });
        binding.profileRetryButton.setOnClickListener(clicked -> load());
        binding.reportUserButton.setOnClickListener(clicked ->
                ReportDialog.show(requireContext(), "user", userId, userId));
        binding.blockUserButton.setOnClickListener(clicked -> toggleBlock());
        if (!ownProfile) blockRepository.isBlocked(currentUserId, userId, (value, successful) -> {
            blocked = value; updateBlockButton();
        });
    }

    @Override public void onResume() { super.onResume(); if (userId != null) load(); }

    private void load() {
        binding.profileLoading.setVisibility(View.VISIBLE);
        binding.profileError.setVisibility(View.GONE);
        binding.profileContent.setVisibility(View.GONE);
        userRepository.loadProfile(userId, new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) { if (binding != null) { bindProfile(profile); loadPosts(); } }
            @Override public void onNotFound() { showError(); }
            @Override public void onFailure() { showError(); }
        });
    }

    private void bindProfile(UserProfile profile) {
        if (binding == null) return;
        binding.profileName.setText(profile.displayName.isBlank()
                ? getString(R.string.foodlink_member) : profile.displayName);
        binding.profileBio.setText(profile.bio.isBlank()
                ? getString(R.string.profile_bio_empty) : profile.bio);
        binding.profileResidence.setText(getString(R.string.profile_lives_in,
                CountryNames.name(profile.residenceCountryCode)));
        Glide.with(this).load(profile.photoUrl).placeholder(R.drawable.ic_nav_profile)
                .error(R.drawable.ic_nav_profile).circleCrop()
                .diskCacheStrategy(DiskCacheStrategy.NONE).skipMemoryCache(true)
                .into(binding.profileImage);
        binding.profileLoading.setVisibility(View.GONE);
        binding.profileContent.setVisibility(View.VISIBLE);
    }

    private void loadPosts() {
        binding.profilePostsLoading.setVisibility(View.VISIBLE);
        postRepository.loadByAuthor(userId, new PostRepository.AuthorPostsCallback() {
            @Override public void onSuccess(List<FoodPostSummary> posts) {
                if (binding == null) return;
                binding.profilePostsLoading.setVisibility(View.GONE);
                adapter.replaceAll(posts);
                binding.profilePostList.setVisibility(posts.isEmpty() ? View.GONE : View.VISIBLE);
                binding.profilePostsEmpty.setVisibility(posts.isEmpty() ? View.VISIBLE : View.GONE);
                binding.profilePostCount.setText(getResources().getQuantityString(
                        R.plurals.profile_post_count, posts.size(), posts.size()));
                binding.profilePostsStat.setText(posts.size() + "\n投稿");
            }
            @Override public void onFailure() {
                if (binding == null) return;
                binding.profilePostsLoading.setVisibility(View.GONE);
                binding.profilePostsEmpty.setVisibility(View.VISIBLE);
                binding.profilePostsEmpty.setText(R.string.profile_posts_load_failed);
            }
        });
    }

    private void openPost(FoodPostSummary post) {
        Intent intent = new Intent(requireContext(), PostDetailActivity.class);
        intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.id);
        startActivity(intent);
    }

    private void showError() {
        if (binding == null) return;
        binding.profileLoading.setVisibility(View.GONE);
        binding.profileContent.setVisibility(View.GONE);
        binding.profileError.setVisibility(View.VISIBLE);
    }

    private void toggleBlock() {
        if (blocked) { updateBlock(false); return; }
        new MaterialAlertDialogBuilder(requireContext()).setTitle(R.string.block_user_title)
                .setMessage(R.string.block_user_message).setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.block_user, (dialog, which) -> updateBlock(true)).show();
    }

    private void updateBlock(boolean value) {
        binding.blockUserButton.setEnabled(false);
        blockRepository.setBlocked(currentUserId, userId, value, successful -> {
            if (binding == null) return;
            binding.blockUserButton.setEnabled(true);
            if (successful) { blocked = value; updateBlockButton(); Toast.makeText(requireContext(), R.string.block_updated, Toast.LENGTH_SHORT).show(); }
            else Toast.makeText(requireContext(), R.string.block_update_failed, Toast.LENGTH_LONG).show();
        });
    }

    private void updateBlockButton() {
        if (binding != null) { binding.blockUserButton.setText(blocked ? R.string.unblock_user : R.string.block_user); }
    }

    @Override public void onDestroyView() { binding = null; super.onDestroyView(); }
}
