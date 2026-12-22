package jp.ac.meijou.android.a20260903teamwork;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.List;

import jp.ac.meijou.android.a20260903teamwork.data.FavoriteRepository;
import jp.ac.meijou.android.a20260903teamwork.data.PostRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.FragmentFavoritesBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;

public class FavoritesFragment extends Fragment {
    private FragmentFavoritesBinding binding;
    private final FavoriteRepository favoriteRepository = new FavoriteRepository();
    private final PostRepository postRepository = new PostRepository();
    private final UserRepository userRepository = new UserRepository();
    private PostAdapter adapter;
    private DocumentSnapshot lastDocument;
    private FirebaseUser currentUser;
    private boolean loading;
    private boolean hasMore;
    private boolean initialized;
    private int requestGeneration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentFavoritesBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthFlowRouter.openAndClear(requireActivity(), MainActivity.class);
            return;
        }
        adapter = new PostAdapter(((ProfileFragment) requireParentFragment()).translationBar(),
                userRepository, post -> {
            Intent intent = new Intent(requireContext(), PostDetailActivity.class);
            intent.putExtra(PostDetailActivity.EXTRA_POST_ID, post.id);
            startActivity(intent);
        }, (post, favorite) -> { if (!favorite && binding != null) refresh(); });
        GridLayoutManager layoutManager = new GridLayoutManager(requireContext(), 2);
        layoutManager.setSpanSizeLookup(new GridLayoutManager.SpanSizeLookup() {
            @Override public int getSpanSize(int position) { return 1; }
        });
        binding.favoriteList.setLayoutManager(layoutManager);
        binding.favoriteList.setAdapter(adapter);
        binding.favoriteList.addOnScrollListener(new RecyclerView.OnScrollListener() {
            @Override
            public void onScrolled(@NonNull RecyclerView recyclerView, int dx, int dy) {
                if (dy > 0 && hasMore && !loading
                        && layoutManager.findLastVisibleItemPosition() >= adapter.getItemCount() - 4) {
                    loadFavoritePage(false, requestGeneration);
                }
            }
        });
        binding.favoritesRefresh.setColorSchemeResources(R.color.foodlink_terracotta);
        binding.favoritesRefresh.setOnRefreshListener(this::refresh);
        binding.favoritesRetryButton.setOnClickListener(clicked -> refresh());
        binding.findFoodButton.setOnClickListener(clicked ->
                ProfileFragment.showExplore(requireActivity()));
        initialized = true;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (initialized) refresh();
    }

    private void refresh() {
        requestGeneration++;
        lastDocument = null;
        hasMore = true;
        showInitialLoading();
        loadFavoritePage(true, requestGeneration);
    }

    private void loadFavoritePage(boolean replace, int generation) {
        if (loading && !replace) return;
        loading = true;
        if (!replace) binding.favoritesMoreLoading.setVisibility(View.VISIBLE);
        favoriteRepository.loadPage(currentUser.getUid(), lastDocument,
                new FavoriteRepository.PageCallback() {
                    @Override
                    public void onSuccess(List<String> postIds, DocumentSnapshot last,
                                          boolean pageHasMore) {
                        if (!isCurrent(generation)) return;
                        lastDocument = last;
                        hasMore = pageHasMore;
                        loadPosts(postIds, replace, generation);
                    }

                    @Override
                    public void onFailure() {
                        if (!isCurrent(generation)) return;
                        loading = false;
                        finishLoading();
                        if (adapter.getItemCount() == 0) showError();
                        else Toast.makeText(requireContext(), R.string.more_favorites_load_failed,
                                Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void loadPosts(List<String> postIds, boolean replace, int generation) {
        postRepository.loadSummaries(postIds, new PostRepository.SummariesCallback() {
            @Override
            public void onSuccess(List<FoodPostSummary> posts, List<String> missingPostIds) {
                if (!isCurrent(generation)) return;
                for (String missingId : missingPostIds) {
                    favoriteRepository.setFavorite(currentUser.getUid(), missingId, false,
                            successful -> { });
                }
                if (replace) adapter.replaceAll(posts);
                else adapter.append(posts);
                if (posts.isEmpty() && hasMore) {
                    loading = false;
                    loadFavoritePage(false, generation);
                    return;
                }
                loading = false;
                finishLoading();
                showContentOrEmpty();
            }

            @Override
            public void onFailure() {
                if (!isCurrent(generation)) return;
                loading = false;
                finishLoading();
                if (adapter.getItemCount() == 0) showError();
                else Toast.makeText(requireContext(), R.string.more_favorites_load_failed,
                        Toast.LENGTH_LONG).show();
            }
        });
    }

    private boolean isCurrent(int generation) {
        return isAdded() && binding != null && generation == requestGeneration;
    }

    private void showInitialLoading() {
        loading = true;
        binding.favoritesRefresh.setRefreshing(false);
        binding.favoritesLoading.setVisibility(View.VISIBLE);
        binding.favoritesError.setVisibility(View.GONE);
        binding.favoritesEmpty.setVisibility(View.GONE);
        binding.favoriteList.setVisibility(View.GONE);
    }

    private void finishLoading() {
        binding.favoritesLoading.setVisibility(View.GONE);
        binding.favoritesMoreLoading.setVisibility(View.GONE);
        binding.favoritesRefresh.setRefreshing(false);
    }

    private void showContentOrEmpty() {
        boolean empty = adapter.getItemCount() == 0;
        binding.favoritesError.setVisibility(View.GONE);
        binding.favoritesEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        binding.favoriteList.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    private void showError() {
        binding.favoritesError.setVisibility(View.VISIBLE);
        binding.favoritesEmpty.setVisibility(View.GONE);
        binding.favoriteList.setVisibility(View.GONE);
    }

    @Override
    public void onDestroyView() {
        requestGeneration++;
        if (binding != null) binding.favoriteList.setAdapter(null);
        binding = null;
        initialized = false;
        super.onDestroyView();
    }
}
