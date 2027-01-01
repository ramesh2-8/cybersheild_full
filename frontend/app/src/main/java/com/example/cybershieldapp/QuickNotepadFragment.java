package com.example.cybershieldapp;

import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.InputType;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cybershieldapp.network.ApiClient;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

public class QuickNotepadFragment extends Fragment {

    private static final String PREFS_NAME = "officer_tools_prefs";
    private static final String KEY_NOTES_PREFIX = "quick_notes_";
    private static final String TAG = "QuickNotepadFrag";

    private EditText etNote;
    private Button btnAdd;
    private RecyclerView rvNotes;
    private View emptyContainer;
    private NotesAdapter adapter;
    private final List<NotesAdapter.Note> noteList = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_quick_notepad, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        etNote = view.findViewById(R.id.et_note);
        btnAdd = view.findViewById(R.id.btn_add_note);
        rvNotes = view.findViewById(R.id.rv_notes);
        emptyContainer = view.findViewById(R.id.tv_empty_container);

        rvNotes.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new NotesAdapter(noteList, new NotesAdapter.OnNoteActionListener() {
            @Override
            public void onEditNote(int position, NotesAdapter.Note note) {
                showEditNoteDialog(position, note);
            }

            @Override
            public void onDeleteNote(int position, NotesAdapter.Note note) {
                confirmDeleteNote(position);
            }
        });
        rvNotes.setAdapter(adapter);

        btnAdd.setOnClickListener(v -> {
            String noteText = etNote.getText().toString().trim();
            if (noteText.isEmpty()) {
                etNote.setError("Please enter a note");
                Toast.makeText(requireContext(), "Note cannot be empty", Toast.LENGTH_SHORT).show();
                return;
            }
            etNote.setError(null);
            etNote.setText("");
            addNoteLocallyAndSync(noteText);
        });

        loadNotesFromLocal();
        fetchNotesFromServerIfEmpty();
    }

    private int getUserId() {
        return requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE).getInt("user_id", 1);
    }

    private void addNoteLocallyAndSync(String noteText) {
        String timestamp = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
        NotesAdapter.Note newNote = new NotesAdapter.Note(UUID.randomUUID().toString(), noteText, timestamp);
        noteList.add(0, newNote);
        saveNotesToLocal();
        refreshNotesUi();
        Toast.makeText(requireContext(), "Note added", Toast.LENGTH_SHORT).show();

        // Best-effort sync to backend
        syncNewNoteToServer(noteText);
    }

    private void showEditNoteDialog(int position, NotesAdapter.Note note) {
        EditText input = new EditText(requireContext());
        input.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_FLAG_MULTI_LINE | InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        input.setMinLines(3);
        input.setText(note.note);
        input.setSelection(input.getText().length());

        LinearLayout container = new LinearLayout(requireContext());
        container.setOrientation(LinearLayout.VERTICAL);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        container.setPadding(pad, pad / 2, pad, 0);
        container.addView(input);

        AlertDialog dialog = new AlertDialog.Builder(requireContext())
                .setTitle("Edit Note")
                .setView(container)
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Save", null)
                .create();

        dialog.setOnShowListener(d -> dialog.getButton(AlertDialog.BUTTON_POSITIVE).setOnClickListener(v -> {
            String updated = input.getText().toString().trim();
            if (updated.isEmpty()) {
                input.setError("Note cannot be empty");
                return;
            }
            if (position >= 0 && position < noteList.size()) {
                noteList.get(position).note = updated;
                saveNotesToLocal();
                refreshNotesUi();
                Toast.makeText(requireContext(), "Note updated", Toast.LENGTH_SHORT).show();
            }
            dialog.dismiss();
        }));
        dialog.show();
    }

    private void confirmDeleteNote(int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Note")
                .setMessage("Are you sure you want to delete this note?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    if (position >= 0 && position < noteList.size()) {
                        noteList.remove(position);
                        saveNotesToLocal();
                        refreshNotesUi();
                        Toast.makeText(requireContext(), "Note deleted", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void loadNotesFromLocal() {
        noteList.clear();
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_NOTES_PREFIX + getUserId(), "[]");
        try {
            JSONArray arr = new JSONArray(raw);
            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                noteList.add(new NotesAdapter.Note(
                        obj.optString("id", UUID.randomUUID().toString()),
                        obj.optString("note", ""),
                        obj.optString("created_at", "")
                ));
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to parse local notes", e);
        }
        refreshNotesUi();
    }

    private void saveNotesToLocal() {
        JSONArray arr = new JSONArray();
        for (NotesAdapter.Note n : noteList) {
            try {
                JSONObject obj = new JSONObject();
                obj.put("id", n.id);
                obj.put("note", n.note);
                obj.put("created_at", n.createdAt);
                arr.put(obj);
            } catch (Exception ignored) {}
        }
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_NOTES_PREFIX + getUserId(), arr.toString())
                .apply();
    }

    private void refreshNotesUi() {
        adapter.setNotes(new ArrayList<>(noteList));
        if (noteList.isEmpty()) {
            emptyContainer.setVisibility(View.VISIBLE);
            rvNotes.setVisibility(View.GONE);
        } else {
            emptyContainer.setVisibility(View.GONE);
            rvNotes.setVisibility(View.VISIBLE);
        }
    }

    private void fetchNotesFromServerIfEmpty() {
        if (!noteList.isEmpty()) return;
        final int userId = getUserId();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ApiClient.BASE_URL + "get_notes.php?user_id=" + userId);
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("GET");
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);
                int code = conn.getResponseCode();
                if (code >= 200 && code < 400) {
                    try (InputStream in = new BufferedInputStream(conn.getInputStream());
                         BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        JSONObject resp = new JSONObject(sb.toString());
                        if (resp.optBoolean("success")) {
                            JSONArray arr = resp.optJSONArray("notes");
                            if (arr != null && arr.length() > 0 && isAdded() && getActivity() != null) {
                                List<NotesAdapter.Note> remoteNotes = new ArrayList<>();
                                for (int i = 0; i < arr.length(); i++) {
                                    JSONObject obj = arr.getJSONObject(i);
                                    remoteNotes.add(new NotesAdapter.Note(
                                            obj.optString("id"),
                                            obj.optString("note"),
                                            obj.optString("created_at")
                                    ));
                                }
                                getActivity().runOnUiThread(() -> {
                                    if (!isAdded() || !noteList.isEmpty()) return;
                                    noteList.addAll(remoteNotes);
                                    saveNotesToLocal();
                                    refreshNotesUi();
                                });
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.d(TAG, "Server notes unavailable, using local storage");
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }

    private void syncNewNoteToServer(String noteText) {
        final int userId = getUserId();
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ApiClient.BASE_URL + "add_note.php");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setDoOutput(true);
                conn.setConnectTimeout(5000);
                conn.setReadTimeout(5000);

                JSONObject payload = new JSONObject();
                payload.put("user_id", userId);
                payload.put("note", noteText);

                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }
                conn.getResponseCode();
            } catch (Exception e) {
                Log.d(TAG, "Offline note sync skipped");
            } finally {
                if (conn != null) conn.disconnect();
            }
        }).start();
    }
}
