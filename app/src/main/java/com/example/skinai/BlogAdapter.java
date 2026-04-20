package com.example.skinai;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.net.Uri;
import android.view.*;
import android.widget.*;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.List;

public class BlogAdapter extends RecyclerView.Adapter<BlogAdapter.BlogViewHolder> {

    Context context;
    List<BlogItem> list;

    public BlogAdapter(Context context, List<BlogItem> list) {
        this.context = context;
        this.list = list;
    }

    @NonNull
    @Override
    public BlogViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_blog, parent, false);
        return new BlogViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull BlogViewHolder holder, int position) {
        BlogItem item = list.get(position);

        holder.title.setText(item.title);
        holder.summary.setText(item.summary);
        holder.category.setText(item.category);

        Glide.with(context)
                .load(item.imageUrl)
                .placeholder(R.drawable.ic_launcher_background)
                .error(R.drawable.ic_launcher_background)
                .into(holder.image);

        // Read More button → opens browser
        holder.btnReadMore.setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(item.articleUrl));
            context.startActivity(intent);
        });

        // Share
        holder.btnShare.setOnClickListener(v -> {
            Intent shareIntent = new Intent(Intent.ACTION_SEND);
            shareIntent.setType("text/plain");
            shareIntent.putExtra(Intent.EXTRA_SUBJECT, item.title);
            shareIntent.putExtra(Intent.EXTRA_TEXT,
                    item.title + "\n\n" + item.summary + "\n\nRead more: " + item.articleUrl);
            context.startActivity(Intent.createChooser(shareIntent, "Share via"));
        });

        // Save toggle
        SharedPreferences prefs = context.getSharedPreferences("SkinAI_Saved", Context.MODE_PRIVATE);
        String saved = prefs.getString("saved_blogs", "[]");
        boolean isSaved = saved.contains(item.title);
        holder.btnSave.setText(isSaved ? "✓ Saved" : "Save");

        holder.btnSave.setOnClickListener(v -> {
            try {
                SharedPreferences p = context.getSharedPreferences("SkinAI_Saved", Context.MODE_PRIVATE);
                String existing = p.getString("saved_blogs", "[]");
                JSONArray array = new JSONArray(existing);

                for (int i = 0; i < array.length(); i++) {
                    if (array.getJSONObject(i).getString("title").equals(item.title)) {
                        Toast.makeText(context, "Already saved!", Toast.LENGTH_SHORT).show();
                        return;
                    }
                }

                JSONObject entry = new JSONObject();
                entry.put("title", item.title);
                entry.put("summary", item.summary);
                entry.put("articleUrl", item.articleUrl);
                entry.put("imageUrl", item.imageUrl);
                entry.put("category", item.category);

                array.put(entry);
                p.edit().putString("saved_blogs", array.toString()).apply();

                holder.btnSave.setText("✓ Saved");
                Toast.makeText(context, "Article saved!", Toast.LENGTH_SHORT).show();

            } catch (Exception e) {
                Toast.makeText(context, "Save failed", Toast.LENGTH_SHORT).show();
            }
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class BlogViewHolder extends RecyclerView.ViewHolder {
        ImageView image;
        TextView title, summary, category;
        Button btnShare, btnSave, btnReadMore;

        public BlogViewHolder(@NonNull View itemView) {
            super(itemView);
            image = itemView.findViewById(R.id.blogImage);
            title = itemView.findViewById(R.id.blogTitle);
            summary = itemView.findViewById(R.id.blogSummary);
            category = itemView.findViewById(R.id.blogCategory);
            btnShare = itemView.findViewById(R.id.btnShare);
            btnSave = itemView.findViewById(R.id.btnSave);
            btnReadMore = itemView.findViewById(R.id.btnReadMore);
        }
    }
}