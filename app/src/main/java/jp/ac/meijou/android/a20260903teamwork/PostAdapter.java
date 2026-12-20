package jp.ac.meijou.android.a20260903teamwork;

import android.content.res.ColorStateList;
import android.view.*;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;
import com.bumptech.glide.Glide;
import com.google.firebase.auth.FirebaseAuth;
import java.util.*;
import jp.ac.meijou.android.a20260903teamwork.data.FavoriteRepository;
import jp.ac.meijou.android.a20260903teamwork.data.UserRepository;
import jp.ac.meijou.android.a20260903teamwork.databinding.ItemFoodPostBinding;
import jp.ac.meijou.android.a20260903teamwork.model.FoodPostSummary;
import jp.ac.meijou.android.a20260903teamwork.util.CountryNames;

public class PostAdapter extends RecyclerView.Adapter<PostAdapter.Holder> {
    private final List<FoodPostSummary> posts=new ArrayList<>();
    private final OnPostClickListener listener;
    private final FavoriteChangeListener favoriteChangeListener;
    private final FavoriteRepository favorites=new FavoriteRepository();
    private final String uid;
    private final UserRepository users;
    private final Map<String, String> names = new HashMap<>();
    public PostAdapter(UserRepository users,OnPostClickListener listener){
        this(users,listener,null);
    }
    public PostAdapter(UserRepository users,OnPostClickListener listener,FavoriteChangeListener favoriteChangeListener){
        this.users = users;
        this.listener=listener;this.favoriteChangeListener=favoriteChangeListener;
        String value=FirebaseAuth.getInstance().getUid();uid=value==null?"":value;
    }
    public void replaceAll(List<FoodPostSummary> values){posts.clear();posts.addAll(values);notifyDataSetChanged();}
    public void append(List<FoodPostSummary> values){int start=posts.size();posts.addAll(values);notifyItemRangeInserted(start,values.size());}
    @NonNull public Holder onCreateViewHolder(@NonNull ViewGroup parent,int type){
        return new Holder(ItemFoodPostBinding.inflate(LayoutInflater.from(parent.getContext()),parent,false));
    }
    public void onBindViewHolder(@NonNull Holder holder,int position){holder.bind(posts.get(position));}
    public int getItemCount(){return posts.size();}
    class Holder extends RecyclerView.ViewHolder{
        final ItemFoodPostBinding b; FoodPostSummary post; boolean saved,loaded;
        Holder(ItemFoodPostBinding binding){super(binding.getRoot());b=binding;}
        void bind(FoodPostSummary value){
            post=value;loaded=false;saved=false;b.postSaveButton.setEnabled(false);paintSave();
            b.postTitle.setText(value.title);
            b.postLocalName.setText(value.story);
            b.postLocalName.setVisibility(value.story.isBlank() ? View.GONE : View.VISIBLE);
            b.postCountry.setText(CountryNames.join(value.countryCodes));
            b.postCookingTime.setText(value.hasRecipe ? "レシピあり" : "食卓投稿");
            b.postDifficulty.setText(value.cookingMinutes > 0 ? value.cookingMinutes + "分" : "");
            b.postAuthor.setText(names.getOrDefault(value.authorId, "FoodLinkメンバー"));
            if (!names.containsKey(value.authorId)) {
                users.loadDisplayName(value.authorId, name -> {
                    names.put(value.authorId, name);
                    if (post == value) b.postAuthor.setText(name);
                });
            }
            b.postAuthor.setOnClickListener(view -> {
                android.content.Intent intent = new android.content.Intent(view.getContext(), ProfileActivity.class);
                intent.putExtra(ProfileActivity.EXTRA_USER_ID, value.authorId);
                view.getContext().startActivity(intent);
            });
            Glide.with(b.postImage).load(value.imageUrl).placeholder(R.drawable.ic_food_placeholder)
                .error(R.drawable.ic_food_placeholder).centerCrop().into(b.postImage);
            b.getRoot().setOnClickListener(v->listener.onPostClick(value));
            b.postSaveButton.setOnClickListener(v->toggle());
            if(uid.isBlank())return;
            String id=value.id;favorites.isFavorite(uid,id,new FavoriteRepository.StatusCallback(){
                public void onLoaded(boolean favorite){if(post!=null&&id.equals(post.id)){saved=favorite;loaded=true;b.postSaveButton.setEnabled(true);paintSave();}}
                public void onFailure(){if(post!=null&&id.equals(post.id)){loaded=true;b.postSaveButton.setEnabled(true);}}
            });
        }
        void toggle(){if(!loaded||post==null||uid.isBlank())return;boolean next=!saved;b.postSaveButton.setEnabled(false);String id=post.id;
            favorites.setFavorite(uid,id,next,ok->{if(post==null||!id.equals(post.id))return;b.postSaveButton.setEnabled(true);
                if(ok){saved=next;paintSave();Toast.makeText(b.getRoot().getContext(),saved?"保存しました":"保存を解除しました",Toast.LENGTH_SHORT).show();
                    if(favoriteChangeListener!=null)favoriteChangeListener.onChanged(post,saved);}
                else Toast.makeText(b.getRoot().getContext(),R.string.favorite_update_failed,Toast.LENGTH_LONG).show();
            });
        }
        void paintSave(){b.postSaveButton.setIconResource(saved?R.drawable.ic_heart_filled:R.drawable.ic_heart_outline);int color=ContextCompat.getColor(b.getRoot().getContext(),saved?R.color.foodlink_terracotta:R.color.foodlink_indigo);
            b.postSaveButton.setIconTint(ColorStateList.valueOf(color));b.postSaveButton.setContentDescription(saved?"保存済み":"保存する");}
    }
    public interface OnPostClickListener{void onPostClick(FoodPostSummary post);}
    public interface FavoriteChangeListener{void onChanged(FoodPostSummary post,boolean favorite);}
}
