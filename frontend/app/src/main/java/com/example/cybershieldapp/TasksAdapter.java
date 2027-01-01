package com.example.cybershieldapp;

import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.CheckBox;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class TasksAdapter extends RecyclerView.Adapter<TasksAdapter.ViewHolder> {

    public interface OnTaskActionListener {
        void onItemClick(int position, Task task);
        void onToggleComplete(int position, Task task, boolean isCompleted);
        void onEditTask(int position, Task task);
        void onDeleteTask(int position, Task task);
    }

    private List<Task> tasks;
    private final OnTaskActionListener listener;

    public TasksAdapter(List<Task> tasks, OnTaskActionListener listener) {
        this.tasks = tasks;
        this.listener = listener;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_task, parent, false);
        return new ViewHolder(v);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
        Task t = tasks.get(position);
        holder.tvTitle.setText(t.getTitle() != null ? t.getTitle() : "(no title)");

        String desc = t.getDescription() != null ? t.getDescription().trim() : "";
        if (desc.isEmpty()) {
            holder.tvDescription.setVisibility(View.GONE);
        } else {
            holder.tvDescription.setVisibility(View.VISIBLE);
            holder.tvDescription.setText(desc);
        }

        String status = t.getStatus() != null ? t.getStatus().toLowerCase() : "pending";
        boolean isCompleted = status.contains("complete") || status.contains("done");

        holder.cbCompleted.setOnCheckedChangeListener(null);
        holder.cbCompleted.setChecked(isCompleted);
        if (isCompleted) {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() | Paint.STRIKE_THRU_TEXT_FLAG);
            holder.tvTitle.setTextColor(Color.parseColor("#888888"));
        } else {
            holder.tvTitle.setPaintFlags(holder.tvTitle.getPaintFlags() & (~Paint.STRIKE_THRU_TEXT_FLAG));
            holder.tvTitle.setTextColor(Color.parseColor("#212121"));
        }

        holder.cbCompleted.setOnCheckedChangeListener((buttonView, checked) -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onToggleComplete(pos, tasks.get(pos), checked);
            }
        });

        int statusColorRes = android.R.color.holo_orange_dark;
        if (isCompleted) statusColorRes = android.R.color.holo_green_dark;
        else if (status.contains("progress")) statusColorRes = android.R.color.holo_blue_dark;
        int statusColor = ContextCompat.getColor(holder.viewStatusDot.getContext(), statusColorRes);
        holder.viewStatusDot.setBackgroundTintList(ColorStateList.valueOf(statusColor));

        String priority = t.getPriority() != null && !t.getPriority().isEmpty() ? t.getPriority() : "Low";
        holder.tvPriority.setText(priority);
        int pColor;
        if (priority.equalsIgnoreCase("high")) pColor = Color.parseColor("#D32F2F");
        else if (priority.equalsIgnoreCase("medium")) pColor = Color.parseColor("#FFA000");
        else pColor = Color.parseColor("#388E3C");
        holder.tvPriority.setBackgroundTintList(ColorStateList.valueOf(pColor));
        holder.tvPriority.setTextColor(Color.WHITE);

        holder.tvDueDate.setText(t.getDue_date() != null && !t.getDue_date().isEmpty()
                ? "Due: " + t.getDue_date()
                : "No due date");

        holder.itemView.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onItemClick(pos, tasks.get(pos));
            }
        });

        holder.btnEdit.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onEditTask(pos, tasks.get(pos));
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onDeleteTask(pos, tasks.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return tasks == null ? 0 : tasks.size();
    }

    public void setTasks(List<Task> newTasks) {
        this.tasks = newTasks;
        notifyDataSetChanged();
    }

    static class ViewHolder extends RecyclerView.ViewHolder {
        CheckBox cbCompleted;
        View viewStatusDot;
        TextView tvTitle, tvDescription, tvPriority, tvDueDate;
        MaterialButton btnEdit, btnDelete;

        ViewHolder(@NonNull View itemView) {
            super(itemView);
            cbCompleted = itemView.findViewById(R.id.cbTaskCompleted);
            viewStatusDot = itemView.findViewById(R.id.viewStatusDot);
            tvTitle = itemView.findViewById(R.id.tvTitle);
            tvDescription = itemView.findViewById(R.id.tvDescription);
            tvPriority = itemView.findViewById(R.id.tvPriority);
            tvDueDate = itemView.findViewById(R.id.tvDueDate);
            btnEdit = itemView.findViewById(R.id.btnEditTask);
            btnDelete = itemView.findViewById(R.id.btnDeleteTask);
        }
    }
}
