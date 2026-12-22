package jp.ac.meijou.android.a20260903teamwork;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.google.firebase.firestore.DocumentSnapshot;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import jp.ac.meijou.android.a20260903teamwork.data.StorageRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemSearchUserBinding;

final class SearchUserAdapter extends RecyclerView.Adapter<SearchUserAdapter.Holder> {
    private final List<DocumentSnapshot> rows = new ArrayList<>();
    private final Consumer<String> openProfile;

    SearchUserAdapter(Consumer<String> openProfile) {
        this.openProfile = openProfile;
    }

    void clear() {
        int count = rows.size();
        rows.clear();
        notifyItemRangeRemoved(0, count);
    }

    void append(List<DocumentSnapshot> docs) {
        int start = rows.size();
        rows.addAll(docs);
        notifyItemRangeInserted(start, docs.size());
    }

    @Override public int getItemCount() { return rows.size(); }

    @NonNull @Override public Holder onCreateViewHolder(@NonNull ViewGroup parent, int type) {
        return new Holder(ItemSearchUserBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override public void onBindViewHolder(@NonNull Holder holder, int position) {
        ItemSearchUserBinding row = holder.row;
        DocumentSnapshot user = rows.get(position);
        String handle = user.getString("accountId");
        row.displayName.setText(user.getString("displayName"));
        row.handle.setText(handle == null ? "" : "@" + handle);
        row.handle.setVisibility(handle == null || handle.isEmpty() ? View.GONE : View.VISIBLE);
        Glide.with(row.avatar).load(StorageRepository.displayUrl(user.getString("photoUrl")))
                .circleCrop().placeholder(R.drawable.ic_nav_profile).error(R.drawable.ic_nav_profile)
                .into(row.avatar);
        row.getRoot().setOnClickListener(v -> openProfile.accept(user.getId()));
    }

    static final class Holder extends RecyclerView.ViewHolder {
        final ItemSearchUserBinding row;
        Holder(ItemSearchUserBinding row) {
            super(row.getRoot());
            this.row = row;
        }
    }
}
