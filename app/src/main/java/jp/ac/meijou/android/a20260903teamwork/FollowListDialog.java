package jp.ac.meijou.android.a20260903teamwork;

import android.view.LayoutInflater;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.tabs.TabLayout;
import jp.ac.meijou.android.a20260903teamwork.databinding.SheetFollowListBinding;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.annotation.NonNull;
import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;
import jp.ac.meijou.android.a20260903teamwork.data.FollowRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemFollowPersonBinding;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;

public class FollowListDialog extends BottomSheetDialogFragment {
    private final FollowRepository follows = new FollowRepository();
    private final UserRepository users = new UserRepository();

    static FollowListDialog forUser(String uid, boolean followers, String name) {
        Bundle args = new Bundle();
        args.putString("uid", uid);
        args.putString("name", name);
        args.putBoolean("followers", followers);
        FollowListDialog dialog = new FollowListDialog();
        dialog.setArguments(args);
        return dialog;
    }

    private int generation;
    private boolean selectedFollowers;

    @Override public View onCreateView(@NonNull LayoutInflater inflater, ViewGroup container, Bundle state) {
        var sheet = SheetFollowListBinding.inflate(inflater, container, false);
        selectedFollowers = (state == null ? requireArguments() : state).getBoolean("followers");
        sheet.owner.setText(requireArguments().getString("name"));
        sheet.close.setOnClickListener(v -> dismiss());
        sheet.tabs.selectTab(sheet.tabs.getTabAt(selectedFollowers ? 1 : 0));
        sheet.tabs.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override public void onTabSelected(TabLayout.Tab tab) {
                selectedFollowers = tab.getPosition() == 1;
                populate(sheet);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) { sheet.scroll.smoothScrollTo(0, 0); }
        });
        populate(sheet);
        return sheet.getRoot();
    }

    @Override public void onStart() {
        super.onStart();
        var dialog = (BottomSheetDialog) requireDialog();
        int height = (int) (dialog.getWindow().getDecorView().getResources().getDisplayMetrics().heightPixels * .78);
        requireView().getLayoutParams().height = height;
        requireView().requestLayout();
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);
    }

    @Override public void onSaveInstanceState(@NonNull Bundle state) {
        super.onSaveInstanceState(state);
        state.putBoolean("followers", selectedFollowers);
    }

    @Override public void onDestroyView() {
        generation++;
        super.onDestroyView();
    }

    private void populate(SheetFollowListBinding sheet) {
        generation++;
        sheet.body.removeAllViews();
        sheet.scroll.scrollTo(0, 0);
        Button more = new android.widget.Button(requireContext(), null, android.R.attr.borderlessButtonStyle);
        more.setTextColor(requireContext().getColor(R.color.foodlink_terracotta_dark));
        sheet.body.addView(more);
        load(sheet.body, more, requireArguments().getString("uid"), selectedFollowers, null);
    }

    private void load(LinearLayout body, Button more, String uid, boolean followers, DocumentSnapshot last) {
        int request = generation;
        more.setText(R.string.loading);
        more.setEnabled(false);
        follows.page(uid, followers, last).addOnCompleteListener(task -> {
            if (request != generation || !isAdded() || getDialog() == null) return;
            more.setEnabled(true);
            if (!task.isSuccessful()) {
                more.setText(R.string.retry);
                more.setOnClickListener(v -> load(body, more, uid, followers, last));
                return;
            }
            var documents = task.getResult().getDocuments();
            for (DocumentSnapshot link : documents) {
                String id = link.getString(followers ? "followerId" : "targetUserId");
                if (id == null || id.isBlank() || id.contains("/")) continue;
                ItemFollowPersonBinding row = ItemFollowPersonBinding.inflate(getLayoutInflater(), body, false);
                body.addView(row.getRoot(), body.getChildCount() - 1);
                bindPerson(row, id);
            }
            if (body.getChildCount() == 1) {
                TextView empty = new TextView(requireContext());
                empty.setText(followers ? R.string.profile_followers_empty : R.string.profile_follow_empty);
                empty.setGravity(android.view.Gravity.CENTER);
                empty.setPadding(0, 32, 0, 32);
                body.addView(empty, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            }
            more.setVisibility(documents.size() == FollowRepository.PAGE_SIZE ? View.VISIBLE : View.GONE);
            more.setText(R.string.profile_more_results);
            if (!documents.isEmpty()) {
                DocumentSnapshot next = documents.get(documents.size() - 1);
                more.setOnClickListener(v -> load(body, more, uid, followers, next));
            }
        });
    }

    private void bindPerson(ItemFollowPersonBinding row, String uid) {
        int request = generation;
        row.name.setText(R.string.loading);
        row.handle.setVisibility(View.GONE);
        users.loadProfile(uid, new UserRepository.ProfileCallback() {
            @Override public void onSuccess(UserProfile profile) {
                if (request != generation || !isAdded() || getDialog() == null) return;
                row.name.setText(profile.displayName);
                FollowButton.bind(requireActivity(), row.follow, uid, () -> {
                    if (isAdded()) getParentFragmentManager().setFragmentResult("follow_changed", new Bundle());
                });
                if (!profile.accountId.isEmpty()) {
                    row.handle.setVisibility(View.VISIBLE);
                    row.handle.setText("@" + profile.accountId);
                }
                Glide.with(FollowListDialog.this).load(profile.photoUrl).circleCrop()
                        .placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile).into(row.avatar);
                row.getRoot().setOnClickListener(v -> startActivity(new Intent(requireContext(), ProfileActivity.class)
                        .putExtra(ProfileActivity.EXTRA_USER_ID, uid)));
            }
            @Override public void onNotFound() { row.name.setText(R.string.profile_not_found); }
            @Override public void onFailure() {
                row.name.setText(R.string.retry);
                row.getRoot().setOnClickListener(v -> bindPerson(row, uid));
            }
        });
    }
}
