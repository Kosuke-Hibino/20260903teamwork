package jp.ac.meijou.android.a20260903teamwork;

import android.app.Activity;
import android.content.Context;
import android.content.ContextWrapper;
import android.content.Intent;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import jp.ac.meijou.android.a20260903teamwork.data.FavoriteRepository;
import jp.ac.meijou.android.a20260903teamwork.data.LikeRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemFoodPostBinding;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemSearchPostBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.Holder> {
    private final List<FoodPostSummary> posts = new ArrayList<>();
    private final OnPostClickListener listener;
    private final FavoriteChangeListener favoriteChangeListener;
    private final FavoriteRepository favorites = new FavoriteRepository();
    private final String uid = FirebaseAuth.getInstance().getUid();
    private final UserRepository users;
    private final Map<String, String> names = new HashMap<>();
    private final Map<String, String> photos = new HashMap<>();
    private final Set<String> loading = new HashSet<>();
    private final Map<String, Boolean> saved = new HashMap<>();
    private final Set<String> reading = new HashSet<>();
    private final Set<String> writing = new HashSet<>();
    private final LikeRepository likes = new LikeRepository();
    private final Map<String, Boolean> liked = new HashMap<>();
    private final Set<String> readingLikes = new HashSet<>();
    private final Set<String> writingLikes = new HashSet<>();
    final DishRatings dishRatings = new DishRatings();
    private final Map<String, DishOrder.Rating> ratings = new HashMap<>();
    private final Set<String> pendingRatings = new HashSet<>();
    private int generation;
    private boolean searchLayout;
    private final TranslationBar translationBar;

    public PostAdapter(TranslationBar translationBar, UserRepository users, OnPostClickListener listener) {
        this(translationBar, users, listener, null);
    }

    public PostAdapter(TranslationBar translationBar, UserRepository users, OnPostClickListener listener,
                       FavoriteChangeListener favoriteChangeListener) {
        this.translationBar = translationBar;
        this.users = users;
        this.listener = listener;
        this.favoriteChangeListener = favoriteChangeListener;
    }

    public void setSearchLayout(boolean search) { searchLayout = search; }

    public void replaceAll(List<FoodPostSummary> values) {
        if (posts.equals(values)) return;
        posts.clear();
        posts.addAll(values);
        notifyDataSetChanged();
    }

    public void append(List<FoodPostSummary> values) {
        int start = posts.size();
        posts.addAll(values);
        notifyItemRangeInserted(start, values.size());
    }

    // Changing a local text filter should not fetch favorite status on every keystroke.
    void refreshFavorites() {
        if (posts.isEmpty() && saved.isEmpty() && ratings.isEmpty() && pendingRatings.isEmpty()) return;
        if (!searchLayout) dishRatings.clear();
        ratings.clear();
        pendingRatings.clear();
        generation++;
        reading.clear();
        saved.clear();
        readingLikes.clear();
        liked.clear();
        notifyItemRangeChanged(0, posts.size(), "favorite");
    }

    void resetRatings() {
        dishRatings.clear();
        ratings.clear();
        pendingRatings.clear();
        generation++;
        reading.clear();
        readingLikes.clear();
    }

    private void loadRating(FoodPostSummary post) {
        String id = post.id;
        if (ratings.containsKey(id) || !pendingRatings.add(id)) return;
        int request = generation;
        dishRatings.get(id, post.authorId).addOnCompleteListener(task -> {
                    if (request != generation) return;
                    pendingRatings.remove(id);
                    if (!task.isSuccessful()) return;
                    ratings.put(id, task.getResult());
                    for (int i = 0; i < posts.size(); i++) {
                        if (posts.get(i).id.equals(id)) notifyItemChanged(i, "rating");
                    }
                });
    }

    private void loadAuthor(String id) {
        if (id.isBlank() || names.containsKey(id) || !loading.add(id)) return;
        users.loadProfile(id, new UserRepository.ProfileCallback() {
            public void onSuccess(UserProfile profile) {
                photos.put(id, profile.photoUrl);
                complete(profile.displayName);
            }
            public void onNotFound() { complete(""); }
            public void onFailure() { loading.remove(id); }
            private void complete(String name) {
                loading.remove(id);
                names.put(id, name == null ? "" : name);
                for (int i = 0; i < posts.size(); i++) {
                    if (posts.get(i).authorId.equals(id)) notifyItemChanged(i, "author");
                }
            }
        });
    }

    private void favoriteChanged(String id) {
        for (int i = 0; i < posts.size(); i++) {
            if (posts.get(i).id.equals(id)) notifyItemChanged(i, "favorite");
        }
    }

    private void loadFavorite(String id) {
        if (uid == null || saved.containsKey(id) || writing.contains(id) || !reading.add(id)) return;
        int request = generation;
        favorites.isFavorite(uid, id, new FavoriteRepository.StatusCallback() {
            public void onLoaded(boolean favorite) {
                if (request != generation) return;
                reading.remove(id);
                saved.put(id, favorite);
                favoriteChanged(id);
            }
            public void onFailure() {
                if (request != generation) return;
                reading.remove(id);
            }
        });
    }

    private void toggle(FoodPostSummary post, View button) {
        Context context = button.getContext();
        if (uid == null) {
            openLogin(context);
            return;
        }
        String id = post.id;
        if (!saved.containsKey(id)) {
            loadFavorite(id);
            Toast.makeText(context, R.string.favorite_update_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!writing.add(id)) return;
        boolean next = !saved.get(id);
        Context app = context.getApplicationContext();
        button.setEnabled(false);
        favorites.setFavorite(uid, id, next, ok -> {
            writing.remove(id);
            if (ok) saved.put(id, next);
            favoriteChanged(id);
            if (ok) {
                Toast.makeText(app, next ? R.string.dish_saved : R.string.dish_unsaved, Toast.LENGTH_SHORT).show();
                if (favoriteChangeListener != null) favoriteChangeListener.onChanged(post, next);
            } else {
                Toast.makeText(app, R.string.favorite_update_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void openLogin(Context context) {
        while (context instanceof ContextWrapper && !(context instanceof Activity)) {
            context = ((ContextWrapper) context).getBaseContext();
        }
        if (context instanceof Activity) GuestGate.openLogin((Activity) context);
    }

    private void likeChanged(String id) {
        for (int i = 0; i < posts.size(); i++) {
            if (posts.get(i).id.equals(id)) notifyItemChanged(i, "like");
        }
    }

    private void loadLike(FoodPostSummary post) {
        String id = post.id;
        if (uid == null || uid.equals(post.authorId) || liked.containsKey(id)
                || writingLikes.contains(id) || !readingLikes.add(id)) return;
        int request = generation;
        likes.isLiked(uid, id, new FavoriteRepository.StatusCallback() {
            public void onLoaded(boolean value) {
                if (request != generation) return;
                readingLikes.remove(id);
                liked.put(id, value);
                likeChanged(id);
            }
            public void onFailure() {
                if (request == generation) readingLikes.remove(id);
            }
        });
    }

    private void toggleLike(FoodPostSummary post, View button) {
        Context context = button.getContext(), app = context.getApplicationContext();
        String id = post.id;
        if (uid == null) {
            openLogin(context);
            return;
        }
        if (uid.equals(post.authorId)) {
            Toast.makeText(app, R.string.like_own_dish, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!liked.containsKey(id)) {
            loadLike(post);
            Toast.makeText(app, R.string.like_failed, Toast.LENGTH_SHORT).show();
            return;
        }
        if (!writingLikes.add(id)) return;
        boolean next = !liked.get(id);
        button.setEnabled(false);
        likes.setLiked(uid, id, next, ok -> {
            writingLikes.remove(id);
            if (ok) {
                liked.put(id, next);
                LikeRepository.remember(id, LikeRepository.count(id, post.likeCount) + (next ? 1 : -1));
            } else Toast.makeText(app, R.string.like_failed, Toast.LENGTH_LONG).show();
            likeChanged(id);
        });
    }

    @Override public int getItemCount() { return posts.size(); }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        LayoutInflater inflater = LayoutInflater.from(parent.getContext());
        if (searchLayout) {
            var search = ItemSearchPostBinding.inflate(inflater, parent, false);
            return new Holder(ItemFoodPostBinding.bind(search.getRoot()), search);
        }
        return new Holder(ItemFoodPostBinding.inflate(inflater, parent, false), null);
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        holder.bind(posts.get(position));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position, @NonNull List<Object> payloads) {
        if (payloads.isEmpty() || holder.post != posts.get(position)) {
            holder.bind(posts.get(position));
            return;
        }
        if (payloads.contains("author")) holder.showAuthor();
        if (payloads.contains("favorite")) holder.showFavorite();
        if (payloads.contains("like") || payloads.contains("favorite")) holder.showLike();
        if (payloads.contains("rating") || payloads.contains("favorite")) holder.showRating();
    }

    class Holder extends RecyclerView.ViewHolder {
        final ItemFoodPostBinding b;
        final ItemSearchPostBinding search;
        FoodPostSummary post;

        Holder(ItemFoodPostBinding binding, ItemSearchPostBinding search) {
            super(binding.getRoot());
            b = binding;
            this.search = search;
            if (search != null) {
                search.searchAvatar.setOnClickListener(v -> search.postAuthor.performClick());
                search.postAuthor.setOnClickListener(view -> {
                    if (post.authorId.isBlank()) return;
                    Intent intent = new Intent(view.getContext(), ProfileActivity.class);
                    intent.putExtra(ProfileActivity.EXTRA_USER_ID, post.authorId);
                    view.getContext().startActivity(intent);
                });
            }
            b.getRoot().setOnClickListener(v -> listener.onPostClick(post));
            b.postSaveButton.setOnClickListener(v -> toggle(post, v));
            b.postLike.setOnClickListener(v -> toggleLike(post, v));
        }

        void showAuthor() {
            if (search == null) return;
            String name = names.getOrDefault(post.authorId, "");
            search.postAuthor.setText(name.isBlank() ? itemView.getContext().getString(R.string.foodlink_member) : name);
            Glide.with(search.searchAvatar).load(photos.get(post.authorId)).circleCrop()
                    .placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile).into(search.searchAvatar);
        }

        void showCookingTags() {
            String timeStr = LanguageUtils.formatCookingTime(itemView.getContext(), post.cookingTime);
            String diffStr = LanguageUtils.formatDifficulty(itemView.getContext(), post.difficulty);
            StringBuilder tagBuilder = new StringBuilder();
            if (!timeStr.isEmpty()) tagBuilder.append(timeStr);
            if (!diffStr.isEmpty()) {
                if (tagBuilder.length() > 0) tagBuilder.append("  |  ");
                tagBuilder.append(diffStr);
            }

            if (tagBuilder.length() > 0) {
                b.postCookingTags.setVisibility(View.VISIBLE);
                b.postCookingTags.setText(tagBuilder.toString());
                if (search != null) {
                    search.postCookingTags.setVisibility(View.VISIBLE);
                    search.postCookingTags.setText(tagBuilder.toString());
                }
            } else {
                b.postCookingTags.setVisibility(View.GONE);
                if (search != null) search.postCookingTags.setVisibility(View.GONE);
            }
        }

        void showRating() {
            var rating = ratings.get(post.id);
            String label = rating == null ? null : rating.label(itemView.getResources().getConfiguration().getLocales().get(0));
            b.postRating.setVisibility(label != null ? View.VISIBLE : (search == null ? View.INVISIBLE : View.GONE));
            if (search != null) search.postRating.setVisibility(label != null ? View.VISIBLE : View.GONE);
            if (label == null) {
                loadRating(post);
                return;
            }
            android.text.SpannableString line = new android.text.SpannableString(label);
            if (label.startsWith("★")) line.setSpan(new android.text.style.ForegroundColorSpan(
                    ContextCompat.getColor(itemView.getContext(), R.color.foodlink_saffron)), 0, 1, 0);
            b.postRating.setText(line);
            if (search != null) search.postRating.setText(line);
        }

        void showLike() {
            b.postLike.setEnabled(!writingLikes.contains(post.id));
            LikeView.show(b.postLike, Boolean.TRUE.equals(liked.get(post.id)),
                    LikeRepository.count(post.id, post.likeCount));
            loadLike(post);
        }

        void showFavorite() {
            boolean active = Boolean.TRUE.equals(saved.get(post.id));
            b.postSaveButton.setEnabled(!writing.contains(post.id));
            b.postSaveButton.setIconResource(active ? R.drawable.ic_bookmark_filled : R.drawable.ic_bookmark_outline);
            int color = ContextCompat.getColor(itemView.getContext(), active
                    ? R.color.foodlink_terracotta : R.color.foodlink_indigo);
            b.postSaveButton.setIconTint(ColorStateList.valueOf(color));
            b.postSaveButton.setContentDescription(itemView.getContext().getString(active ? R.string.saved : R.string.save_to_favorites));
            loadFavorite(post.id);
        }

        void bind(FoodPostSummary value) {
            post = value;
            b.postTitle.setText(value.title);
            var translation = new PostTranslation(translationBar).add(b.postTitle);
            if (search != null) {
                search.postLocalName.setText(value.story);
                search.postLocalName.setVisibility(value.story.isBlank() ? View.GONE : View.VISIBLE);
                translation.add(search.postLocalName);
                showAuthor();
                loadAuthor(value.authorId);
            }
            translation.start();
            // The list card keeps the space so that the heart stays on the right.
            b.postCountry.setVisibility(!value.countryCodes.isEmpty() ? View.VISIBLE : search == null ? View.GONE : View.INVISIBLE);
            b.postCountry.setText(value.countryCodes.isEmpty() ? "" : CountryNames.join(value.countryCodes, itemView.getResources().getConfiguration().getLocales().get(0)));
            String tags = LanguageUtils.tags(itemView.getContext(), value.cookingTime, value.difficulty);
            b.postTags.setText(tags);
            b.postTags.setVisibility(!tags.isEmpty() ? View.VISIBLE : search == null ? View.INVISIBLE : View.GONE);
            showFavorite();
            showLike();
            showCookingTags();
            showRating();
            var photo = Glide.with(b.postImage).load(value.imageUrl).placeholder(R.drawable.ic_food_placeholder)
                    .error(R.drawable.ic_food_placeholder);
            photo.centerCrop().into(b.postImage);
        }
    }

    public interface OnPostClickListener { void onPostClick(FoodPostSummary post); }
    public interface FavoriteChangeListener { void onChanged(FoodPostSummary post, boolean favorite); }
}