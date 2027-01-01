package com.example.cybershieldapp;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.util.List;

public class NotesAdapter extends RecyclerView.Adapter<NotesAdapter.VH> {

    public interface OnNoteActionListener {
        void onEditNote(int position, Note note);
        void onDeleteNote(int position, Note note);
    }

    static class Note {
        String id;
        String note;
        String createdAt;

        Note(String id, String note, String createdAt) {
            this.id = id;
            this.note = note;
            this.createdAt = createdAt;
        }
    }

    private List<Note> notes;
    private final OnNoteActionListener listener;

    NotesAdapter(List<Note> notes, OnNoteActionListener listener) {
        this.notes = notes;
        this.listener = listener;
    }

    void setNotes(List<Note> notes) {
        this.notes = notes;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_note, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Note n = notes.get(position);
        holder.tvNote.setText(n.note);
        holder.tvDate.setText(n.createdAt != null ? n.createdAt : "");

        holder.btnEdit.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onEditNote(pos, notes.get(pos));
            }
        });

        holder.btnDelete.setOnClickListener(v -> {
            int pos = holder.getAdapterPosition();
            if (listener != null && pos != RecyclerView.NO_POSITION) {
                listener.onDeleteNote(pos, notes.get(pos));
            }
        });
    }

    @Override
    public int getItemCount() {
        return notes == null ? 0 : notes.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView tvNote, tvDate;
        MaterialButton btnEdit, btnDelete;

        VH(@NonNull View itemView) {
            super(itemView);
            tvNote = itemView.findViewById(R.id.tv_note_text);
            tvDate = itemView.findViewById(R.id.tv_note_date);
            btnEdit = itemView.findViewById(R.id.btn_edit_note);
            btnDelete = itemView.findViewById(R.id.btn_delete_note);
        }
    }
}
