package jp.ac.meijou.android.a20260903teamwork;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

/**
 * 【投稿リスト用 RecyclerView アダプター】
 * 検索画面での投稿カード表示（投稿日時、料理の国バッジ、スライド写真 ViewPager2、タグ、いいね、保存処理）を担当
 */
public class PostAdapter extends RecyclerView.Adapter<PostAdapter.PostViewHolder> {

    public interface OnPostClickListener {
        void onPostClick(Post post);
    }

    public interface OnPostActionListener {
        void onActionChanged();
    }

    private final List<Post> postList;
    private final OnPostClickListener clickListener;
    private OnPostActionListener actionListener;

    public PostAdapter(List<Post> postList, OnPostClickListener clickListener) {
        this.postList = postList;
        this.clickListener = clickListener;
    }

    public void setActionListener(OnPostActionListener actionListener) {
        this.actionListener = actionListener;
    }

    @NonNull
    @Override
    public PostViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_post, parent, false);
        return new PostViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PostViewHolder holder, int position) {
        Post post = postList.get(position);
        holder.bind(post, clickListener, actionListener);
    }

    @Override
    public int getItemCount() {
        return postList.size();
    }

    static class PostViewHolder extends RecyclerView.ViewHolder {
        private final ImageView userImageView;
        private final TextView userNameText;
        private final TextView countryTagText;
        private final TextView postDateText;
        private final TextView snsTagText;
        private final TextView postTitleText;
        private final TextView dishCountryTagText;
        private final TextView cookingTagsText;
        private final ViewPager2 postViewPager;
        private final TextView postDescText;
        private final Button likeButton;
        private final Button saveButton;

        public PostViewHolder(@NonNull View itemView) {
            super(itemView);
            userImageView = itemView.findViewById(R.id.item_user_image);
            userNameText = itemView.findViewById(R.id.item_user_name);
            countryTagText = itemView.findViewById(R.id.item_country_tag);
            postDateText = itemView.findViewById(R.id.item_post_date);
            snsTagText = itemView.findViewById(R.id.item_sns_tag);
            postTitleText = itemView.findViewById(R.id.item_post_title);
            dishCountryTagText = itemView.findViewById(R.id.item_dish_country_tag);
            cookingTagsText = itemView.findViewById(R.id.item_cooking_tags);
            postViewPager = itemView.findViewById(R.id.item_post_view_pager);
            postDescText = itemView.findViewById(R.id.item_post_description);
            likeButton = itemView.findViewById(R.id.item_like_button);
            saveButton = itemView.findViewById(R.id.item_save_button);
        }

        public void bind(Post post, OnPostClickListener clickListener, OnPostActionListener actionListener) {
            userNameText.setText(post.getUserName());
            countryTagText.setText(LanguageUtils.formatCountry(itemView.getContext(), post.getUserCountry()));
            snsTagText.setText(post.getPrimarySnsPlatform());

            // 投稿日時のフォーマット表示
            if (post.getCreatedAt() > 0) {
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy/MM/dd", Locale.JAPAN);
                postDateText.setText(sdf.format(new Date(post.getCreatedAt())));
            } else {
                postDateText.setText("");
            }

            String title = post.getTitle() != null && !post.getTitle().isEmpty()
                    ? post.getTitle()
                    : "無題の料理投稿";
            postTitleText.setText(title);

            // 料理の国バッジ表示（例: 🍽️ Italy 🇮🇹）
            if (post.getCountry() != null && !post.getCountry().trim().isEmpty()) {
                dishCountryTagText.setVisibility(View.VISIBLE);
                dishCountryTagText.setText("🍽️ " + LanguageUtils.formatCountry(itemView.getContext(), post.getCountry()));
            } else {
                dishCountryTagText.setVisibility(View.GONE);
            }

            // 調理時間 ＆ 難易度タグ表示（言語別動的フォーマット）
            String timeStr = LanguageUtils.formatCookingTime(itemView.getContext(), post.getCookingTime());
            String diffStr = LanguageUtils.formatDifficulty(itemView.getContext(), post.getDifficulty());

            StringBuilder tags = new StringBuilder();
            if (!timeStr.isEmpty()) {
                tags.append(timeStr);
            }
            if (!diffStr.isEmpty()) {
                if (tags.length() > 0) tags.append(" | ");
                tags.append(diffStr);
            }

            if (tags.length() > 0) {
                cookingTagsText.setVisibility(View.VISIBLE);
                cookingTagsText.setText(tags.toString());
            } else {
                cookingTagsText.setVisibility(View.GONE);
            }

            // 説明文のプレビュー表示ロジック（未入力時は非表示）
            StringBuilder descBuilder = new StringBuilder();
            if (post.getEpisode() != null && !post.getEpisode().trim().isEmpty()) {
                descBuilder.append(post.getEpisode().trim());
            } else if (post.getIngredients() != null && !post.getIngredients().trim().isEmpty()) {
                descBuilder.append("【材料】\n").append(post.getIngredients().trim());
            } else if (post.getSteps() != null && !post.getSteps().trim().isEmpty()) {
                descBuilder.append("【手順】\n").append(post.getSteps().trim());
            }

            if (descBuilder.length() > 0) {
                postDescText.setVisibility(View.VISIBLE);
                postDescText.setText(descBuilder.toString());
            } else {
                postDescText.setVisibility(View.GONE);
            }

            // 左右スライド写真 (ViewPager2)
            ImagePagerAdapter pagerAdapter = new ImagePagerAdapter(post.getImageUrls());
            postViewPager.setAdapter(pagerAdapter);

            // いいねボタン処理
            updateLikeButtonState(post);
            likeButton.setOnClickListener(v -> {
                post.setLiked(!post.isLiked());
                if (post.isLiked()) {
                    post.setLikeCount(post.getLikeCount() + 1);
                } else {
                    post.setLikeCount(Math.max(0, post.getLikeCount() - 1));
                }
                FirebaseRepository.getInstance().updatePost(post);
                updateLikeButtonState(post);
                if (actionListener != null) actionListener.onActionChanged();
            });

            // ブックマーク保存ボタン処理
            updateSaveButtonState(post);
            saveButton.setOnClickListener(v -> {
                post.setSaved(!post.isSaved());
                FirebaseRepository.getInstance().updatePost(post);
                updateSaveButtonState(post);
                if (actionListener != null) actionListener.onActionChanged();
            });

            itemView.setOnClickListener(v -> {
                if (clickListener != null) {
                    clickListener.onPostClick(post);
                }
            });
        }

        private void updateLikeButtonState(Post post) {
            Context ctx = itemView.getContext();
            if (post.isLiked()) {
                likeButton.setText(ctx.getString(R.string.btn_liked) + " " + post.getLikeCount());
                likeButton.setTextColor(0xFFD32F2F);
            } else {
                likeButton.setText(ctx.getString(R.string.btn_like) + " " + post.getLikeCount());
                likeButton.setTextColor(0xFFE53935);
            }
        }

        private void updateSaveButtonState(Post post) {
            Context ctx = itemView.getContext();
            if (post.isSaved()) {
                saveButton.setText(ctx.getString(R.string.btn_saved));
                saveButton.setTextColor(0xFFF57C00);
            } else {
                saveButton.setText(ctx.getString(R.string.btn_save));
                saveButton.setTextColor(0xFFF57C00);
            }
        }
    }
}