package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.text.DateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentMadeItBinding;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemMadeItBinding;

public final class MadeItFragment extends Fragment {
    private static final int PAGE_SIZE = 10;
    private static long revision;
    private final FirebaseFirestore db = FirebaseFirestore.getInstance();
    private final List<DocumentSnapshot> reports = new ArrayList<>();
    private final Map<String, DocumentSnapshot> links = new HashMap<>();
    private final ReviewsAdapter adapter = new ReviewsAdapter();
    private FragmentMadeItBinding binding;
    private boolean byAuthor;
    private TranslationBar translationBar;
    private DocumentSnapshot cursor;
    private int generation;
    private long loadedRevision;

    public MadeItFragment() { super(R.layout.fragment_made_it); }

    public static MadeItFragment forAuthor(String uid) { return create("authorId", uid); }
    static MadeItFragment forPost(String postId) { return create("sourcePostId", postId); }

    private static MadeItFragment create(String field, String id) {
        Bundle args = new Bundle();
        args.putString(field, id);
        MadeItFragment fragment = new MadeItFragment();
        fragment.setArguments(args);
        return fragment;
    }

    @Override public void onViewCreated(@NonNull View view, Bundle state) {
        binding = FragmentMadeItBinding.bind(view);
        byAuthor = requireArguments().containsKey("authorId");
        translationBar = byAuthor ? ((ProfileFragment) requireParentFragment()).translationBar()
                : requireActivity().findViewById(R.id.translation_bar);
        binding.reviewsList.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.reviewsList.setNestedScrollingEnabled(byAuthor);
        if (!byAuthor) {
            view.getLayoutParams().height = ViewGroup.LayoutParams.WRAP_CONTENT;
            var params = (android.widget.LinearLayout.LayoutParams) binding.reviewsList.getLayoutParams();
            params.height = ViewGroup.LayoutParams.WRAP_CONTENT;
            params.weight = 0;
            binding.reviewsList.setLayoutParams(params);
            getParentFragmentManager().setFragmentResultListener(MadeItDialog.RESULT,
                    getViewLifecycleOwner(), (key, result) -> {
                        revision++;
                        reload();
                    });
        } else {
            int padding = getResources().getDimensionPixelSize(R.dimen.space_4);
            binding.reviewsList.setPadding(padding, 0, padding, padding);
        }
        binding.reviewsList.setAdapter(adapter);
        binding.reviewsMore.setOnClickListener(v -> fetch());
        reload();
    }

    @Override public void onResume() {
        super.onResume();
        if (loadedRevision != revision) reload();
    }

    private void reload() {
        generation++;
        loadedRevision = revision;
        reports.clear();
        links.clear();
        cursor = null;
        adapter.notifyDataSetChanged();
        fetch();
    }

    private void fetch() {
        int request = generation;
        binding.reviewsLoading.setVisibility(View.VISIBLE);
        binding.reviewsStatus.setVisibility(View.GONE);
        // 空の一覧が場所を取ると、読み込み中や空の表示が画面の下に押し出される。
        binding.reviewsList.setVisibility(reports.isEmpty() ? View.GONE : View.VISIBLE);
        binding.reviewsMore.setVisibility(View.GONE);
        String field = byAuthor ? "authorId" : "sourcePostId";
        Query query = db.collection("madeItPosts")
                .whereEqualTo("publicReview", true)
                .whereEqualTo(field, requireArguments().getString(field))
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .limit(PAGE_SIZE);
        if (cursor != null) query = query.startAfter(cursor);
        query.get().addOnCompleteListener(task -> {
            if (binding == null || request != generation) return;
            binding.reviewsLoading.setVisibility(View.GONE);
            if (!task.isSuccessful()) {
                binding.reviewsStatus.setText(R.string.made_it_read_error);
                binding.reviewsStatus.setVisibility(View.VISIBLE);
                binding.reviewsMore.setText(R.string.retry);
                binding.reviewsMore.setVisibility(View.VISIBLE);
                return;
            }
            var page = task.getResult().getDocuments();
            if (!page.isEmpty()) {
                int start = reports.size();
                reports.addAll(page);
                cursor = reports.get(reports.size()-1);
                adapter.notifyItemRangeInserted(start, page.size());
                binding.reviewsList.setVisibility(View.VISIBLE);
                for (DocumentSnapshot report : page) loadLink(request, linkId(report));
            }
            binding.reviewsMore.setText(R.string.made_it_more);
            binding.reviewsMore.setVisibility(page.size() == PAGE_SIZE ? View.VISIBLE : View.GONE);
            binding.reviewsStatus.setText(R.string.made_it_empty);
            binding.reviewsStatus.setVisibility(reports.isEmpty() ? View.VISIBLE : View.GONE);
        });
    }

    private String linkId(DocumentSnapshot report) {
        return report.getString(byAuthor ? "sourcePostId" : "authorId");
    }

    // A recipe links to its reviewers. A profile links back to the original dishes.
    private void loadLink(int request, String id) {
        if (id == null || id.isBlank() || id.contains("/") || links.containsKey(id)) return;
        links.put(id, null);
        db.collection(byAuthor ? "posts" : "users").document(id).get().addOnCompleteListener(task -> {
            if (binding == null || request != generation) return;
            if (task.isSuccessful() && (byAuthor || !task.getResult().exists()
                    || FirebaseAuth.getInstance().getUid() != null
                    || Boolean.TRUE.equals(task.getResult().get("publicProfile")))) {
                links.put(id, task.getResult());
            } else links.remove(id);
            for (int i = 0; i < reports.size(); i++) {
                if (id.equals(linkId(reports.get(i)))) adapter.notifyItemChanged(i);
            }
        });
    }

    private void openLink(String id) {
        Intent intent = new Intent(requireContext(), byAuthor ? PostDetailActivity.class : ProfileActivity.class);
        intent.putExtra(byAuthor ? PostDetailActivity.EXTRA_POST_ID : ProfileActivity.EXTRA_USER_ID, id);
        startActivity(intent);
    }

    private void confirmDelete(DocumentSnapshot report) {
        String uid = FirebaseAuth.getInstance().getUid();
        if (uid == null || !uid.equals(report.getString("authorId"))) return;
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.made_it_delete_confirm)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete_short, (dialog, which) ->
                        report.getReference().delete().addOnCompleteListener(task -> {
                            if (!task.isSuccessful()) {
                                if (isAdded()) Toast.makeText(requireContext(), R.string.made_it_delete_failed,
                                        Toast.LENGTH_LONG).show();
                                return;
                            }
                            String url = report.getString("imageUrl");
                            if (url != null && !url.isEmpty()) {
                                StorageRepository storage = new StorageRepository();
                                storage.deleteMadeItImage(uid, report.getId());
                                storage.shutdown();
                            }
                            jp.ac.meijou.android.a20260903teamwork.data.PostRepository.markChanged();
                            revision++;
                            if (binding != null) reload();
                        })).show();
    }

    @Override public void onDestroyView() {
        generation++;
        binding.reviewsList.setAdapter(null);
        translationBar = null;
        binding = null;
        super.onDestroyView();
    }

    private final class ReviewsAdapter extends RecyclerView.Adapter<Row> {
        @NonNull @Override public Row onCreateViewHolder(@NonNull ViewGroup parent, int type) {
            return new Row(ItemMadeItBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
        }

        @Override public int getItemCount() { return reports.size(); }

        @Override public void onBindViewHolder(@NonNull Row holder, int position) {
            DocumentSnapshot report = reports.get(position);
            ItemMadeItBinding row = holder.binding;
            String id = linkId(report);
            DocumentSnapshot linked = links.get(id);
            boolean found = linked != null && linked.exists();
            row.reviewLink.setOnClickListener(found ? v -> openLink(id) : null);
            row.reviewLink.setClickable(found);
            row.reviewLabel.setTag(R.id.translation_bar, null);
            if (found) {
                row.reviewLabel.setText(linked.getString(byAuthor ? "title" : "displayName"));
            } else if (linked != null) {
                row.reviewLabel.setText(byAuthor ? R.string.made_it_missing : R.string.made_it_deleted_user);
            } else if (links.containsKey(id)) {
                row.reviewLabel.setText(R.string.loading);
            } else {
                row.reviewLabel.setText(byAuthor ? R.string.made_it_unavailable : R.string.foodlink_member);
            }
            row.reviewAvatar.setVisibility(byAuthor ? View.GONE : View.VISIBLE);
            if (!byAuthor) {
                String avatar = found ? StorageRepository.displayUrl(linked.getString("photoUrl")) : "";
                Glide.with(row.reviewAvatar).load(avatar).circleCrop().placeholder(R.drawable.ic_nav_profile)
                        .error(R.drawable.ic_nav_profile).into(row.reviewAvatar);
            }
            var date = report.getDate("createdAt");
            row.reviewDate.setText(date == null ? "" : DateFormat.getDateInstance().format(date));
            row.reviewBody.setText(report.getString("body"));
            Long rating = report.getLong("rating");
            int stars = rating == null ? 0 : rating.intValue();
            new PostTranslation(translationBar).add(row.reviewBody).start();
            if (byAuthor && found) new PostTranslation(translationBar).add(row.reviewLabel).start();
            row.reviewStars.setVisibility(stars == 0 ? View.GONE : View.VISIBLE);
            row.reviewStars.setRating(stars);
            row.reviewStars.setContentDescription(getString(R.string.made_it_rating_desc, stars));
            String url = StorageRepository.displayUrl(report.getString("imageUrl"));
            row.reviewPhoto.setVisibility(url.isBlank() ? View.GONE : View.VISIBLE);
            if (!url.isBlank()) Glide.with(row.reviewPhoto).load(url).fitCenter()
                    .error(R.drawable.ic_food_placeholder).into(row.reviewPhoto);
            else Glide.with(row.reviewPhoto).clear(row.reviewPhoto);
            String uid = FirebaseAuth.getInstance().getUid();
            boolean own = uid != null && uid.equals(report.getString("authorId"));
            row.reviewDelete.setVisibility(own ? View.VISIBLE : View.GONE);
            row.reviewDelete.setOnClickListener(v -> confirmDelete(report));
        }
    }

    private static final class Row extends RecyclerView.ViewHolder {
        final ItemMadeItBinding binding;
        Row(ItemMadeItBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
