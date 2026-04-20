package com.example.skinai;

import android.content.Context;
import android.content.Intent;
import android.view.*;
import android.widget.*;

import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;

import java.text.SimpleDateFormat;
import java.util.*;

public class HistoryAdapter extends RecyclerView.Adapter<HistoryAdapter.ViewHolder> {

    Context context;
    List<HistoryItem> list;

    public HistoryAdapter(Context context, List<HistoryItem> list) {
        this.context = context;
        this.list = list;
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView img;
        TextView result, date, risk;

        public ViewHolder(View v) {
            super(v);
            img = v.findViewById(R.id.imgThumb);
            result = v.findViewById(R.id.txtResult);
            date = v.findViewById(R.id.txtDate);
            risk = v.findViewById(R.id.txtRisk);
        }
    }

    @Override
    public ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(context).inflate(R.layout.item_history, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(ViewHolder holder, int position) {

        HistoryItem item = list.get(position);

        holder.result.setText(item.result);

        // Date
        SimpleDateFormat sdf = new SimpleDateFormat("dd MMM yyyy", Locale.getDefault());
        holder.date.setText(sdf.format(new Date(item.timestamp)));

        // Risk Level
        String riskLevel = item.confidence > 75 ? "High Risk" : "Low Risk";
        holder.risk.setText(riskLevel);

        // Image
        Glide.with(context).load(item.imageUrl).into(holder.img);

        // Click → Details Screen
        holder.itemView.setOnClickListener(v -> {
            Intent intent = new Intent(context, DetailActivity.class);
            intent.putExtra("result", item.result);
            intent.putExtra("confidence", item.confidence);
            intent.putExtra("info", item.info);
            intent.putExtra("image", item.imageUrl);
            context.startActivity(intent);
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }
}