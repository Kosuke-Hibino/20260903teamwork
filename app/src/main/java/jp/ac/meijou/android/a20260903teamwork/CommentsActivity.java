package jp.ac.meijou.android.a20260903teamwork;

import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;
import java.util.ArrayList;
import java.util.Set;

import jp.ac.meijou.android.a20260903teamwork.data.CommentRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.data.BlockRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ActivityCommentsBinding;
import jp.ac.meijou.android.a20260903teamwork.model.PostComment;

public class CommentsActivity extends AppCompatActivity {
    public static final String EXTRA_POST_ID = "post_id";
    public static final String EXTRA_POST_AUTHOR_ID = "post_author_id";
    private static final int MAX_COMMENT_LENGTH = 1000;

    private ActivityCommentsBinding binding;
    private final CommentRepository commentRepository = new CommentRepository();
    private final UserRepository userRepository = new UserRepository();
    private FirebaseUser currentUser;
    private String postId;
    private CommentAdapter adapter;
    private ListenerRegistration listenerRegistration;
    private String postAuthorId;
    private final java.util.Set<String> blockedUserIds = new java.util.HashSet<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        binding = ActivityCommentsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        getWindow().setStatusBarColor(getColor(R.color.foodlink_warm_ivory));
        getWindow().setNavigationBarColor(getColor(R.color.foodlink_surface));
        ViewCompat.setOnApplyWindowInsetsListener(binding.commentsRoot, (view, insets) -> {
            Insets bars = insets.getInsets(WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.ime());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });

        currentUser = FirebaseAuth.getInstance().getCurrentUser();
        if (currentUser == null) {
            AuthFlowRouter.openAndClear(this, WelcomeActivity.class);
            return;
        }
        postId = getIntent().getStringExtra(EXTRA_POST_ID);
        postAuthorId = getIntent().getStringExtra(EXTRA_POST_AUTHOR_ID);
        if (postId == null || postId.isBlank()) {
            finish();
            return;
        }

        adapter = new CommentAdapter(userRepository, currentUser.getUid(),
                postAuthorId == null ? "" : postAuthorId, this::confirmDelete, this::showEditDialog,
                this::openProfile,
                comment -> ReportDialog.show(this, "comment", postId + "_" + comment.id, comment.authorId));
        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setStackFromEnd(true);
        binding.commentList.setLayoutManager(layoutManager);
        binding.commentList.setAdapter(adapter);
        binding.commentsBackButton.setOnClickListener(view -> finish());
        binding.commentsRetryButton.setOnClickListener(view -> loadBlockedUsers());
        binding.sendCommentButton.setOnClickListener(view -> sendComment());
        binding.commentInput.setOnEditorActionListener((view, actionId, event) -> {
            if (actionId == android.view.inputmethod.EditorInfo.IME_ACTION_SEND) {
                sendComment();
                return true;
            }
            return false;
        });
        loadBlockedUsers();
    }

    private void loadBlockedUsers() {
        if (isFinishing() || isDestroyed()) return;
        binding.commentsLoading.setVisibility(View.VISIBLE);
        binding.commentsError.setVisibility(View.GONE);
        new BlockRepository().load(currentUser.getUid(), new BlockRepository.BlocksCallback() {
            @Override public void onSuccess(Set<String> ids) {
                if (isFinishing() || isDestroyed()) return;
                blockedUserIds.clear();
                blockedUserIds.addAll(ids);
                startListening();
            }
            @Override public void onFailure() {
                if (isFinishing() || isDestroyed()) return;
                binding.commentsLoading.setVisibility(View.GONE);
                binding.commentList.setVisibility(View.GONE);
                binding.commentsEmpty.setVisibility(View.GONE);
                binding.commentsError.setVisibility(View.VISIBLE);
            }
        });
    }

    private void startListening() {
        if (isFinishing() || isDestroyed()) return;
        if (listenerRegistration != null) listenerRegistration.remove();
        binding.commentsLoading.setVisibility(View.VISIBLE);
        binding.commentsError.setVisibility(View.GONE);
        listenerRegistration = commentRepository.listen(postId,
                new CommentRepository.CommentsCallback() {
                    @Override
                    public void onChanged(List<PostComment> comments) {
                        binding.commentsLoading.setVisibility(View.GONE);
                        binding.commentsError.setVisibility(View.GONE);
                        List<PostComment> visible = new ArrayList<>();
                        for (PostComment comment : comments) {
                            if (!blockedUserIds.contains(comment.authorId)) visible.add(comment);
                        }
                        adapter.submit(visible);
                        binding.commentsEmpty.setVisibility(
                                visible.isEmpty() ? View.VISIBLE : View.GONE);
                        binding.commentList.setVisibility(
                                visible.isEmpty() ? View.GONE : View.VISIBLE);
                        if (!visible.isEmpty()) {
                            binding.commentList.scrollToPosition(visible.size() - 1);
                        }
                    }

                    @Override
                    public void onFailure() {
                        binding.commentsLoading.setVisibility(View.GONE);
                        binding.commentsEmpty.setVisibility(View.GONE);
                        binding.commentList.setVisibility(View.GONE);
                        binding.commentsError.setVisibility(View.VISIBLE);
                    }
                });
    }

    private void sendComment() {
        String body = binding.commentInput.getText() == null
                ? "" : binding.commentInput.getText().toString().trim();
        binding.commentInputLayout.setError(null);
        if (body.isBlank()) {
            binding.commentInputLayout.setError(getString(R.string.error_comment_required));
            return;
        }
        if (body.length() > MAX_COMMENT_LENGTH) {
            binding.commentInputLayout.setError(getString(R.string.error_comment_too_long));
            return;
        }
        setSending(true);
        commentRepository.add(postId, currentUser.getUid(), body, (successful, commentId) -> {
            setSending(false);
            if (successful) {
                binding.commentInput.setText("");
                ((InputMethodManager) getSystemService(INPUT_METHOD_SERVICE))
                        .hideSoftInputFromWindow(binding.commentInput.getWindowToken(), 0);
            } else {
                Toast.makeText(this, R.string.comment_send_failed, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void setSending(boolean sending) {
        binding.sendCommentButton.setEnabled(!sending);
        binding.commentInput.setEnabled(!sending);
        binding.commentSending.setVisibility(sending ? View.VISIBLE : View.GONE);
    }

    private void confirmDelete(PostComment comment) {
        new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.delete_comment_title)
                .setMessage(R.string.delete_comment_message)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.delete, (dialog, which) ->
                        commentRepository.delete(postId, comment.id, successful -> {
                            if (!successful) Toast.makeText(this,
                                    R.string.comment_delete_failed, Toast.LENGTH_LONG).show();
                        }))
                .show();
    }

    private void showEditDialog(PostComment comment) {
        TextInputEditText input = new TextInputEditText(this);
        input.setText(comment.body);
        input.setSelection(comment.body.length());
        int padding = getResources().getDimensionPixelSize(R.dimen.space_4);
        android.widget.FrameLayout container = new android.widget.FrameLayout(this);
        container.setPadding(padding, 0, padding, 0);
        container.addView(input, new android.widget.FrameLayout.LayoutParams(
                android.view.ViewGroup.LayoutParams.MATCH_PARENT,
                android.view.ViewGroup.LayoutParams.WRAP_CONTENT));
        androidx.appcompat.app.AlertDialog dialog = new MaterialAlertDialogBuilder(this)
                .setTitle(R.string.edit_comment_title)
                .setView(container)
                .setNegativeButton(R.string.cancel, null)
                .setPositiveButton(R.string.save, null)
                .create();
        dialog.setOnShowListener(ignored -> dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE)
                .setOnClickListener(view -> {
                    String body = input.getText() == null ? "" : input.getText().toString().trim();
                    if (body.isBlank()) {
                        input.setError(getString(R.string.error_comment_required));
                        return;
                    }
                    if (body.length() > MAX_COMMENT_LENGTH) {
                        input.setError(getString(R.string.error_comment_too_long));
                        return;
                    }
                    dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setEnabled(false);
                    commentRepository.update(postId, comment.id, body, successful -> {
                        if (successful) dialog.dismiss();
                        else {
                            dialog.getButton(androidx.appcompat.app.AlertDialog.BUTTON_POSITIVE).setEnabled(true);
                            Toast.makeText(this, R.string.comment_edit_failed, Toast.LENGTH_LONG).show();
                        }
                    });
                }));
        dialog.show();
    }

    private void openProfile(String userId) {
        android.content.Intent intent = new android.content.Intent(this, ProfileActivity.class);
        intent.putExtra(ProfileActivity.EXTRA_USER_ID, userId);
        startActivity(intent);
    }

    @Override
    protected void onDestroy() {
        if (listenerRegistration != null) listenerRegistration.remove();
        super.onDestroy();
    }
}
