package jp.ac.meijou.android.a20260903teamwork;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.tabs.TabLayout;
import com.google.firebase.auth.FirebaseAuth;
import jp.ac.meijou.android.a20260903teamwork.data.FollowRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentProfileBinding;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class ProfileFragment extends Fragment {
    private static final String ARG_USER_ID = "user_id";
    private static final String STATE_TAB = "tab";
    private final UserRepository users = new UserRepository();
    private final FollowRepository follows = new FollowRepository();
    private FragmentProfileBinding binding;
    private String uid;
    private boolean own;
    private int tab;
    private int generation;
    private int countRequest;

    public ProfileFragment() { super(R.layout.fragment_profile); }

    public static ProfileFragment newInstance(String userId) {
        ProfileFragment fragment = new ProfileFragment();
        Bundle args = new Bundle();
        args.putString(ARG_USER_ID, userId);
        fragment.setArguments(args);
        return fragment;
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentProfileBinding.bind(view);
        binding.translationBar.restore(state);
        View.OnClickListener settings = v -> startActivity(new Intent(requireContext(), SettingsActivity.class));
        binding.guestSettings.setOnClickListener(settings);
        String current = FirebaseAuth.getInstance().getUid();
        uid = getArguments() == null ? current : getArguments().getString(ARG_USER_ID, current);
        if (uid == null) {
            binding.guestSettings.setVisibility(View.VISIBLE);
            binding.guestContent.setVisibility(View.VISIBLE);
            binding.guestLogin.setOnClickListener(v -> startActivity(new Intent(requireContext(), LoginActivity.class)));
            binding.guestSignup.setOnClickListener(v -> startActivity(new Intent(requireContext(), SignUpActivity.class)));
            binding.guestBrowse.setOnClickListener(v -> showExplore(requireActivity()));
            return;
        }
        own = uid.equals(current);
        binding.profileRetryButton.setOnClickListener(v -> load());
        binding.profileResumeSetup.setOnClickListener(v ->
                AuthFlowRouter.route(requireActivity(), () -> { if (binding != null) load(); }));
        binding.profileErrorLogout.setVisibility(own ? View.VISIBLE : View.GONE);
        binding.profileErrorLogout.setOnClickListener(v -> SettingsActivity.confirmLogout(requireActivity()));
        binding.accountMenu.setVisibility(own ? View.VISIBLE : View.GONE);
        binding.editProfileButton.setVisibility(own ? View.VISIBLE : View.GONE);
        binding.editProfileButton.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EditProfileActivity.class)));
        binding.accountMenu.setOnClickListener(settings);
        binding.followerCount.setOnClickListener(v -> showPeople(true));
        getChildFragmentManager().setFragmentResultListener("follow_changed", getViewLifecycleOwner(),
                (key, result) -> refreshCounts());
        binding.followingCount.setOnClickListener(v -> showPeople(false));

        TabLayout tabs = binding.profileTabs;
        tabs.addTab(tabs.newTab().setText(R.string.profile_posts_tab));
        if (own) tabs.addTab(tabs.newTab().setText(R.string.profile_saved_tab));
        tabs.addTab(tabs.newTab().setText(R.string.profile_reports_tab));
        tab = state == null ? 0 : state.getInt(STATE_TAB);
        if (tab >= tabs.getTabCount()) tab = 0;
        tabs.selectTab(tabs.getTabAt(tab));
        tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab selected) { showPage(selected.getPosition()); }
            @Override public void onTabUnselected(TabLayout.Tab selected) {}
            @Override public void onTabReselected(TabLayout.Tab selected) { binding.profileHeader.setExpanded(true); }
        });
    }

    static void showExplore(android.app.Activity host) {
        if (host instanceof MainActivity main) main.selectTab(R.id.navigation_explore);
        else AuthFlowRouter.openAndClear(host, MainActivity.class);
    }

    TranslationBar translationBar() { return binding.translationBar; }

    private void showPage(int position) {
        if (getChildFragmentManager().isStateSaved()) return;
        tab = position;
        Fragment page;
        if (position == 0) page = ProfilePostsFragment.forUser(uid);
        else if (own && position == 1) page = new FavoritesFragment();
        else page = MadeItFragment.forAuthor(uid);
        getChildFragmentManager().beginTransaction()
                .replace(R.id.profile_page, page).commit();
    }

    @Override public void onSaveInstanceState(@NonNull Bundle out) {
        super.onSaveInstanceState(out);
        if (binding != null) binding.translationBar.save(out);
        out.putInt(STATE_TAB, tab);
    }

    @Override public void onResume() {
        super.onResume();
        binding.translationBar.refreshSetting();
        if (uid != null) load();
    }

    private void load() {
        int request = ++generation;
        if (binding.profileContent.getVisibility() != View.VISIBLE) {
            binding.profileLoading.setVisibility(View.VISIBLE);
        }
        binding.profileError.setVisibility(View.GONE);
        binding.profileResumeSetup.setVisibility(View.GONE);
        binding.profileRetryButton.setVisibility(View.VISIBLE);
        users.loadProfile(uid, new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) {
                if (request != generation || binding == null) return;
                if (own && !profile.onboardingCompleted) {
                    showIncompleteProfile();
                    return;
                }
                bindProfile(profile);
                if (getChildFragmentManager().findFragmentById(R.id.profile_page) == null) showPage(tab);
            }
            @Override public void onNotFound() {
                if (request != generation || binding == null) return;
                if (own) showIncompleteProfile();
                else showError(R.string.profile_not_found);
            }
            @Override public void onFailure() { if (request == generation) showError(R.string.profile_load_failed); }
        });
    }

    private void bindProfile(UserProfile p) {
        binding.profileLoading.setVisibility(View.GONE);
        binding.profileContent.setVisibility(View.VISIBLE);
        binding.profileName.setText(p.displayName.isBlank() ? getString(R.string.foodlink_member) : p.displayName);
        binding.profileHandle.setVisibility(p.accountId.isEmpty() ? View.GONE : View.VISIBLE);
        binding.profileHandle.setText("@" + p.accountId);
        binding.profileBio.setVisibility(p.bio.isEmpty() ? View.GONE : View.VISIBLE);
        binding.profileBio.setText(p.bio);
        new PostTranslation(binding.translationBar).add(binding.profileBio).start();
        binding.profileBio.setOnClickListener(v -> new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.profile_bio).setMessage(binding.profileBio.getText())
                .setPositiveButton(android.R.string.ok, null).show());
        binding.profileResidence.setText(getString(R.string.profile_lives_in, CountryNames.name(p.residenceCountryCode, getResources().getConfiguration().getLocales().get(0))));
        bindSocial(binding.profileSocial, p.snsUrl);
        bindSocial(binding.profileSocial2, p.snsUrl2);
        bindSocial(binding.profileSocial3, p.snsUrl3);
        Glide.with(this).load(p.photoUrl).placeholder(R.drawable.ic_nav_profile)
                .error(R.drawable.ic_nav_profile).circleCrop().into(binding.profileImage);
        refreshCounts();
        if (!own) FollowButton.bind(requireActivity(), binding.followButton, uid, this::refreshCounts);
    }

    private void refreshCounts() {
        if (binding == null) return;
        boolean signedIn = FirebaseAuth.getInstance().getUid() != null;
        binding.followCounts.setVisibility(signedIn ? View.VISIBLE : View.GONE);
        if (!signedIn) return;
        int request = ++countRequest;
        bindCount(binding.followerCount, true, R.string.profile_followers, request);
        bindCount(binding.followingCount, false, R.string.profile_following, request);
    }

    private void bindCount(TextView target, boolean followers, int label, int request) {
        String name = getString(label);
        target.setText(name);
        follows.count(uid, followers).addOnSuccessListener(number -> {
            if (binding != null && request == countRequest) target.setText(number + "  " + name);
        });
    }

    private void showPeople(boolean followers) {
        FollowListDialog.forUser(uid, followers, binding.profileName.getText().toString()).show(getChildFragmentManager(), "people");
    }

    private void showIncompleteProfile() {
        showError(R.string.profile_incomplete);
        binding.profileRetryButton.setVisibility(View.GONE);
        binding.profileResumeSetup.setVisibility(View.VISIBLE);
    }

    private void showError(int message) {
        if (binding == null) return;
        binding.profileLoading.setVisibility(View.GONE);
        binding.profileContent.setVisibility(View.GONE);
        binding.profileError.setVisibility(View.VISIBLE);
        binding.profileErrorMessage.setText(message);
    }

    @Override public void onDestroyView() {
        generation++;
        countRequest++;
        binding = null;
        super.onDestroyView();
    }

    private void bindSocial(android.widget.TextView view, String url) {
        view.setVisibility(url.isEmpty() ? View.GONE : View.VISIBLE);
        view.setText(SocialLink.parse(url).label());
        view.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)).addCategory(Intent.CATEGORY_BROWSABLE));
            } catch (ActivityNotFoundException | SecurityException unavailable) {
                Toast.makeText(requireContext(), R.string.profile_social_failed, Toast.LENGTH_SHORT).show();
            }
        });
    }
}
