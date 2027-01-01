package com.example.cybershieldapp.adapter;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cybershieldapp.R;
import com.example.cybershieldapp.model.CaseItem;

import java.util.ArrayList;
import java.util.List;

public class CaseAdapter extends RecyclerView.Adapter<CaseAdapter.VH> {

    private final List<CaseItem> items = new ArrayList<>();

    public interface OnItemClickListener {
        void onItemClick(CaseItem item);
    }

    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    public void setItems(List<CaseItem> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_case, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        CaseItem c = items.get(position);
        holder.title.setText(c.case_title);
        String meta = (c.status != null ? c.status : "") + " • " + (c.created_at != null ? c.created_at : "");
        holder.meta.setText(meta);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(c);
        });
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, meta;
        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.case_title);
            meta = itemView.findViewById(R.id.case_meta);
        }
    }
}
