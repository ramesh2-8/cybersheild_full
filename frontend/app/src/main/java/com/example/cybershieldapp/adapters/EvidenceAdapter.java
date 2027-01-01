package com.example.cybershieldapp.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cybershieldapp.R;
import com.example.cybershieldapp.models.Evidence;

import java.util.ArrayList;
import java.util.List;

public class EvidenceAdapter extends RecyclerView.Adapter<EvidenceAdapter.ViewHolder> {
    private List<Evidence> items = new ArrayList<>();

    public void setItems(List<Evidence> list) {
        items.clear();
        if (list != null) items.addAll(list);
        notifyDataSetChanged();
    }

    // Click listener
    public interface OnItemClickListener {
        void onItemClick(Evidence evidence);
    }

    private OnItemClickListener listener;

    public void setOnItemClickListener(OnItemClickListener l) { this.listener = l; }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_evidence, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Evidence e = items.get(position);
        holder.name.setText(e.getEvidence_name());
        holder.type.setText(e.getEvidence_type());
        holder.date.setText(e.getUploaded_at() != null ? e.getUploaded_at() : "");
        // thumbnail: keep default image for now. Could load via Glide if file_path is a URL
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) listener.onItemClick(e);
        });
    }

    @Override
    public int getItemCount() { return items.size(); }

    static class ViewHolder extends RecyclerView.ViewHolder {
        ImageView thumb;
        TextView name, type, date;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            thumb = itemView.findViewById(R.id.evidence_thumbnail);
            name = itemView.findViewById(R.id.evidence_name);
            type = itemView.findViewById(R.id.evidence_type);
            date = itemView.findViewById(R.id.evidence_date);
        }
    }
}
