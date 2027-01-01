package com.example.cybershieldapp;

import android.content.Intent;
import android.net.Uri;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class NewsAdapter extends RecyclerView.Adapter<NewsAdapter.VH> {
    List<NewsModel> list;
    public NewsAdapter(List<NewsModel> list) { this.list = list; }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_news, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        NewsModel item = list.get(position);
        holder.title.setText(item.getTitle());
        holder.desc.setText(item.getDescription());
        holder.itemView.setOnClickListener(v -> {
            if (item.getUrl() != null) {
                Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse(item.getUrl()));
                v.getContext().startActivity(i);
            }
        });
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, desc;
        VH(@NonNull View v) {
            super(v);
            title = v.findViewById(R.id.itemTitle);
            desc = v.findViewById(R.id.itemDesc);
        }
    }
}
