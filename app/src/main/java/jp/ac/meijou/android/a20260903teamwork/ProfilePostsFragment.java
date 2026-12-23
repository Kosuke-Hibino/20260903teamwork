package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import java.util.List;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentProfilePostsBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

public class ProfilePostsFragment extends Fragment {
    private FragmentProfilePostsBinding binding;
    private final PostRepository repository = new PostRepository();
    private PostAdapter adapter;
    private DocumentSnapshot cursor;
    private boolean more, loading;
    private int generation;
    private long revision = -1;

    public ProfilePostsFragment() { super(R.layout.fragment_profile_posts); }

    static ProfilePostsFragment forUser(String uid) {
        ProfilePostsFragment page = new ProfilePostsFragment();
        Bundle args = new Bundle();
        args.putString("uid", uid);
        page.setArguments(args);
        return page;
    }

    @Override public void onViewCreated(@NonNull View view, @Nullable Bundle state) {
        binding = FragmentProfilePostsBinding.bind(view);
        adapter = new PostAdapter(((ProfileFragment) requireParentFragment()).translationBar(),
                new UserRepository(), item ->
                startActivity(new Intent(requireContext(), PostDetailActivity.class)
                        .putExtra(PostDetailActivity.EXTRA_POST_ID, item.id)));
        GridLayoutManager layout = new GridLayoutManager(requireContext(), 2);
        binding.posts.setLayoutManager(layout);
        binding.posts.setAdapter(adapter);
        binding.posts.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override public void onScrolled(@NonNull RecyclerView list, int dx, int dy) {
                if (dy > 0 && more && !loading && layout.findLastVisibleItemPosition() >= adapter.getItemCount() - 4)
                    fetch(generation);
            }
        });
    }

    @Override public void onResume() {
        super.onResume();
        if (revision != PostRepository.revision()) {
            revision = PostRepository.revision();
            cursor = null;
            fetch(++generation);
        } else {
            // Rebind bookmark states after returning from a detail screen.
            adapter.refreshFavorites();
        }
    }

    private void fetch(int current) {
        loading = true;
        binding.status.setOnClickListener(null);
        if (adapter.getItemCount() == 0) {
            binding.status.setText(R.string.loading);
            binding.status.setVisibility(View.VISIBLE);
        }
        repository.loadByAuthor(requireArguments().getString("uid"), cursor, new PostRepository.PageCallback() {
            @Override public void onSuccess(List<FoodPostSummary> posts, DocumentSnapshot last, boolean hasMore) {
                if (binding == null || current != generation) return;
                loading = false;
                if (cursor == null) adapter.replaceAll(posts);
                else adapter.append(posts);
                cursor = last;
                more = hasMore;
                binding.status.setVisibility(adapter.getItemCount() == 0 ? View.VISIBLE : View.GONE);
                binding.status.setText(R.string.profile_posts_empty);
            }
            @Override public void onFailure() {
                if (binding == null || current != generation) return;
                loading = false;
                more = false;
                binding.status.setText(getString(R.string.profile_posts_load_failed) + "  " + getString(R.string.retry));
                binding.status.setVisibility(View.VISIBLE);
                binding.status.setOnClickListener(v -> fetch(current));
            }
        });
    }

    @Override public void onDestroyView() {
        generation++;
        revision = -1;
        binding.posts.setAdapter(null);
        binding = null;
        super.onDestroyView();
    }
}
