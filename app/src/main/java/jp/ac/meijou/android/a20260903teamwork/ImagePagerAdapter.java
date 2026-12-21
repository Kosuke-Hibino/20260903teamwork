package jp.ac.meijou.android.a20260903teamwork;

import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class ImagePagerAdapter extends RecyclerView.Adapter<ImagePagerAdapter.ImageViewHolder> {

    private final List<String> imageUrls;

    public ImagePagerAdapter(List<String> imageUrls) {
        this.imageUrls = imageUrls;
    }

    @NonNull
    @Override
    public ImageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_image_pager, parent, false);
        return new ImageViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ImageViewHolder holder, int position) {
        if (imageUrls == null || imageUrls.isEmpty()) {
            holder.imageView.setImageResource(R.drawable.test_post_image);
            holder.indicatorText.setVisibility(View.GONE);
        } else {
            String url = imageUrls.get(position);
            try {
                if (url != null && !url.trim().isEmpty()) {
                    holder.imageView.setImageURI(Uri.parse(url));
                } else {
                    holder.imageView.setImageResource(R.drawable.test_post_image);
                }
            } catch (Exception e) {
                holder.imageView.setImageResource(R.drawable.test_post_image);
            }

            if (imageUrls.size() > 1) {
                holder.indicatorText.setVisibility(View.VISIBLE);
                holder.indicatorText.setText((position + 1) + " / " + imageUrls.size());
            } else {
                holder.indicatorText.setVisibility(View.GONE);
            }
        }
    }

    @Override
    public int getItemCount() {
        return (imageUrls == null || imageUrls.isEmpty()) ? 1 : imageUrls.size();
    }

    static class ImageViewHolder extends RecyclerView.ViewHolder {
        private final ImageView imageView;
        private final TextView indicatorText;

        public ImageViewHolder(@NonNull View itemView) {
            super(itemView);
            imageView = itemView.findViewById(R.id.pager_image_view);
            indicatorText = itemView.findViewById(R.id.pager_indicator_text);
        }
    }
}