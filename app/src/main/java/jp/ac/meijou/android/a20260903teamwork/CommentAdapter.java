package jp.ac.meijou.android.a20260903teamwork;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.PopupMenu;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemCommentBinding;
import jp.ac.meijou.android.a20260903teamwork.model.PostComment;
import jp.ac.meijou.android.a20260903teamwork.model.UserProfile;

public class CommentAdapter extends RecyclerView.Adapter<CommentAdapter.CommentViewHolder> {
    private final List<PostComment> comments = new ArrayList<>();
    private final Map<String, String> authorNames = new HashMap<>();
    private final Map<String, String> authorPhotos = new HashMap<>();
    private final UserRepository userRepository;
    private final String currentUserId;
    private final String postAuthorId;
    private final DeleteListener deleteListener;
    private final EditListener editListener;
    private final ProfileListener profileListener;
    private final ReportListener reportListener;
    private final SimpleDateFormat dateFormat = new SimpleDateFormat("yyyy/MM/dd HH:mm", Locale.JAPAN);

    public CommentAdapter(UserRepository userRepository, String currentUserId,
                          String postAuthorId, DeleteListener deleteListener,
                          EditListener editListener, ProfileListener profileListener,
                          ReportListener reportListener) {
        this.userRepository = userRepository;
        this.currentUserId = currentUserId;
        this.postAuthorId = postAuthorId;
        this.deleteListener = deleteListener;
        this.editListener = editListener;
        this.profileListener = profileListener;
        this.reportListener = reportListener;
    }

    public void submit(List<PostComment> values) {
        comments.clear();
        comments.addAll(values);
        notifyDataSetChanged();
        for (PostComment comment : values) loadAuthor(comment.authorId);
    }

    private void loadAuthor(String uid) {
        if (uid.isBlank() || authorNames.containsKey(uid)) return;
        authorNames.put(uid, "FoodLinkメンバー");
        userRepository.loadProfile(uid, new UserRepository.ProfileCallback() {
            public void onSuccess(UserProfile profile) { authorNames.put(uid, profile.displayName.isBlank() ? "FoodLinkメンバー" : profile.displayName); authorPhotos.put(uid, profile.photoUrl); changed(uid); }
            public void onNotFound() { changed(uid); }
            public void onFailure() { changed(uid); }
        });
    }

    private void changed(String uid) {
        for (int index = 0; index < comments.size(); index++) if (uid.equals(comments.get(index).authorId)) notifyItemChanged(index);
    }

    @NonNull
    @Override
    public CommentViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new CommentViewHolder(ItemCommentBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull CommentViewHolder holder, int position) {
        holder.bind(comments.get(position));
    }

    @Override
    public int getItemCount() {
        return comments.size();
    }

    class CommentViewHolder extends RecyclerView.ViewHolder {
        private final ItemCommentBinding binding;

        CommentViewHolder(ItemCommentBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }

        void bind(PostComment comment) {
            binding.commentAuthor.setText(authorNames.getOrDefault(
                    comment.authorId, "FoodLinkメンバー"));
            binding.commentAuthor.setOnClickListener(view -> profileListener.onOpenProfile(comment.authorId));
            binding.commentAvatar.setOnClickListener(view -> profileListener.onOpenProfile(comment.authorId));
            Glide.with(binding.commentAvatar).load(authorPhotos.get(comment.authorId))
                    .placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile)
                    .circleCrop().into(binding.commentAvatar);
            binding.commentBody.setText(comment.body);
            binding.commentDate.setText(comment.createdAt == null
                    ? itemView.getContext().getString(R.string.sending)
                    : dateFormat.format(comment.createdAt.toDate()));
            binding.postAuthorBadge.setVisibility(
                    comment.authorId.equals(postAuthorId) ? View.VISIBLE : View.GONE);
            binding.commentMoreButton.setOnClickListener(view -> showActions(comment));
        }

        private void showActions(PostComment comment) {
            boolean ownComment = comment.authorId.equals(currentUserId);
            boolean canDelete = ownComment || currentUserId.equals(postAuthorId);
            PopupMenu menu = new PopupMenu(itemView.getContext(), binding.commentMoreButton);
            if (ownComment) menu.getMenu().add(0, 1, 0, R.string.edit_comment);
            if (canDelete) menu.getMenu().add(0, 2, 1, R.string.delete_short);
            if (!ownComment) menu.getMenu().add(0, 3, 2, R.string.report_comment);
            menu.setOnMenuItemClickListener(item -> {
                if (item.getItemId() == 1) editListener.onEdit(comment);
                else if (item.getItemId() == 2) deleteListener.onDelete(comment);
                else if (item.getItemId() == 3) reportListener.onReport(comment);
                return true;
            });
            menu.show();
        }
    }

    public interface DeleteListener {
        void onDelete(PostComment comment);
    }
    public interface EditListener { void onEdit(PostComment comment); }
    public interface ProfileListener { void onOpenProfile(String userId); }
    public interface ReportListener { void onReport(PostComment comment); }
}
