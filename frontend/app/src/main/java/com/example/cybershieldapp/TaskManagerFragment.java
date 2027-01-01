package com.example.cybershieldapp;

import android.app.AlertDialog;
import android.app.DatePickerDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cybershieldapp.network.ApiClient;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;

import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import okhttp3.ResponseBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class TaskManagerFragment extends Fragment {

    private static final String PREFS_NAME = "officer_tools_prefs";
    private static final String KEY_TASKS_PREFIX = "officer_tasks_";

    private RecyclerView rvTasks;
    private TasksAdapter adapter;
    private ProgressBar progressBar;
    private View emptyContainer;
    private final List<Task> taskList = new ArrayList<>();
    private final Gson gson = new Gson();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_task_manager, container, false);

        Button btnCreate = v.findViewById(R.id.btnCreateTask);
        rvTasks = v.findViewById(R.id.rvTasks);
        progressBar = v.findViewById(R.id.progressBar);
        emptyContainer = v.findViewById(R.id.tv_empty_tasks_container);

        rvTasks.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new TasksAdapter(taskList, new TasksAdapter.OnTaskActionListener() {
            @Override
            public void onItemClick(int position, Task task) {
                showTaskDetails(position, task);
            }

            @Override
            public void onToggleComplete(int position, Task task, boolean isCompleted) {
                String newStatus = isCompleted ? "completed" : "pending";
                task.setStatus(newStatus);
                saveTasksLocally();
                refreshTasksUi();
                Toast.makeText(requireContext(),
                        isCompleted ? "Task marked as completed" : "Task marked as pending",
                        Toast.LENGTH_SHORT).show();
                if (task.getId() > 0) {
                    syncTaskStatusToServer(task.getId(), newStatus);
                }
            }

            @Override
            public void onEditTask(int position, Task task) {
                showTaskFormDialog(position, task);
            }

            @Override
            public void onDeleteTask(int position, Task task) {
                confirmDeleteTask(position);
            }
        });
        rvTasks.setAdapter(adapter);

        btnCreate.setOnClickListener(view -> showTaskFormDialog(-1, null));

        loadTasksFromLocal();
        fetchTasksFromServerIfEmpty();

        return v;
    }

    private int getUserId() {
        return requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE).getInt("user_id", 1);
    }

    private void showTaskFormDialog(int editPosition, @Nullable Task existingTask) {
        boolean isEdit = existingTask != null;
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext());
        b.setTitle(isEdit ? "Edit Task" : "Create Task");

        View form = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_create_task, null);
        EditText etTitle = form.findViewById(R.id.etTitle);
        EditText etDescription = form.findViewById(R.id.etDescription);
        Spinner spinner = form.findViewById(R.id.spinnerPriority);
        EditText etDue = form.findViewById(R.id.etDueDate);

        String[] priorities = new String[]{"High", "Medium", "Low"};
        ArrayAdapter<String> arr = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, priorities);
        arr.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinner.setAdapter(arr);

        if (isEdit) {
            etTitle.setText(existingTask.getTitle() != null ? existingTask.getTitle() : "");
            etDescription.setText(existingTask.getDescription() != null ? existingTask.getDescription() : "");
            etDue.setText(existingTask.getDue_date() != null ? existingTask.getDue_date() : "");
            if (existingTask.getPriority() != null) {
                for (int i = 0; i < priorities.length; i++) {
                    if (priorities[i].equalsIgnoreCase(existingTask.getPriority())) {
                        spinner.setSelection(i);
                        break;
                    }
                }
            }
        } else {
            spinner.setSelection(1); // Default Medium
        }

        etDue.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            new DatePickerDialog(
                    requireContext(),
                    (view, year, month, dayOfMonth) -> {
                        String formatted = String.format(Locale.US, "%04d-%02d-%02d", year, month + 1, dayOfMonth);
                        etDue.setText(formatted);
                    },
                    cal.get(Calendar.YEAR),
                    cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)
            ).show();
        });

        b.setView(form);
        b.setNegativeButton("Cancel", (d, i) -> d.dismiss());
        b.setPositiveButton(isEdit ? "Save Changes" : "Create Task", null);
        AlertDialog dlg = b.create();
        dlg.setOnShowListener(dialog -> {
            Button btn = dlg.getButton(AlertDialog.BUTTON_POSITIVE);
            btn.setOnClickListener(v -> {
                String title = etTitle.getText().toString().trim();
                String desc = etDescription.getText().toString().trim();
                String priority = spinner.getSelectedItem().toString();
                String due = etDue.getText().toString().trim();

                if (title.isEmpty()) {
                    etTitle.setError("Task title is required");
                    Toast.makeText(requireContext(), "Please enter a task title", Toast.LENGTH_SHORT).show();
                    return;
                }

                if (isEdit && editPosition >= 0 && editPosition < taskList.size()) {
                    Task t = taskList.get(editPosition);
                    t.setTitle(title);
                    t.setDescription(desc);
                    t.setPriority(priority);
                    t.setDue_date(due);
                    saveTasksLocally();
                    refreshTasksUi();
                    Toast.makeText(requireContext(), "Task updated", Toast.LENGTH_SHORT).show();
                } else {
                    Task newTask = new Task();
                    newTask.setId((int) (System.currentTimeMillis() % Integer.MAX_VALUE));
                    newTask.setTitle(title);
                    newTask.setDescription(desc);
                    newTask.setPriority(priority);
                    newTask.setDue_date(due);
                    newTask.setStatus("pending");

                    taskList.add(0, newTask);
                    saveTasksLocally();
                    refreshTasksUi();
                    Toast.makeText(requireContext(), "Task created", Toast.LENGTH_SHORT).show();
                    syncCreateTaskToServer(title, desc, priority, due);
                }
                dlg.dismiss();
            });
        });
        dlg.show();
    }

    private void confirmDeleteTask(int position) {
        new AlertDialog.Builder(requireContext())
                .setTitle("Delete Task")
                .setMessage("Are you sure you want to delete this task?")
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (d, w) -> {
                    if (position >= 0 && position < taskList.size()) {
                        taskList.remove(position);
                        saveTasksLocally();
                        refreshTasksUi();
                        Toast.makeText(requireContext(), "Task deleted", Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void showTaskDetails(int position, Task task) {
        AlertDialog.Builder b = new AlertDialog.Builder(requireContext());
        View v = LayoutInflater.from(requireContext()).inflate(R.layout.dialog_task_details, null);
        TextView tvTitle = v.findViewById(R.id.tvDetailTitle);
        TextView tvDesc = v.findViewById(R.id.tvDetailDescription);
        Spinner spinnerStatus = v.findViewById(R.id.spinnerStatus);
        TextView tvPriority = v.findViewById(R.id.tvDetailPriority);
        TextView tvDue = v.findViewById(R.id.tvDetailDueDate);

        tvTitle.setText(task.getTitle() != null ? task.getTitle() : "");
        tvDesc.setText(task.getDescription() != null && !task.getDescription().isEmpty() ? task.getDescription() : "No description");
        tvPriority.setText(task.getPriority() != null ? task.getPriority() : "Low");
        tvDue.setText(task.getDue_date() != null && !task.getDue_date().isEmpty() ? task.getDue_date() : "No due date");

        ArrayAdapter<String> arr = new ArrayAdapter<>(requireContext(), android.R.layout.simple_spinner_item, new String[]{"pending", "open", "in progress", "completed"});
        arr.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerStatus.setAdapter(arr);
        if (task.getStatus() != null) {
            int pos = arr.getPosition(task.getStatus().toLowerCase());
            if (pos >= 0) spinnerStatus.setSelection(pos);
        }

        b.setView(v);
        b.setNegativeButton("Close", (d, i) -> d.dismiss());
        b.setPositiveButton("Update Status", (d, i) -> {
            String newStatus = spinnerStatus.getSelectedItem().toString();
            if (position >= 0 && position < taskList.size()) {
                taskList.get(position).setStatus(newStatus);
                saveTasksLocally();
                refreshTasksUi();
                Toast.makeText(requireContext(), "Status updated", Toast.LENGTH_SHORT).show();
            }
            if (task.getId() > 0) {
                syncTaskStatusToServer(task.getId(), newStatus);
            }
        });
        b.show();
    }

    private void loadTasksFromLocal() {
        taskList.clear();
        SharedPreferences prefs = requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        String raw = prefs.getString(KEY_TASKS_PREFIX + getUserId(), "[]");
        try {
            Type listType = new TypeToken<List<Task>>() {}.getType();
            List<Task> saved = gson.fromJson(raw, listType);
            if (saved != null) {
                taskList.addAll(saved);
            }
        } catch (Exception ignored) {}
        refreshTasksUi();
    }

    private void saveTasksLocally() {
        requireContext().getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                .edit()
                .putString(KEY_TASKS_PREFIX + getUserId(), gson.toJson(taskList))
                .apply();
    }

    private void refreshTasksUi() {
        adapter.setTasks(new ArrayList<>(taskList));
        if (taskList.isEmpty()) {
            emptyContainer.setVisibility(View.VISIBLE);
            rvTasks.setVisibility(View.GONE);
        } else {
            emptyContainer.setVisibility(View.GONE);
            rvTasks.setVisibility(View.VISIBLE);
        }
    }

    private void fetchTasksFromServerIfEmpty() {
        if (!taskList.isEmpty()) return;
        progressBar.setVisibility(View.VISIBLE);
        int userId = getUserId();

        ApiService api = ApiClient.getClient().create(ApiService.class);
        api.getTasksRaw(userId).enqueue(new Callback<ResponseBody>() {
            @Override
            public void onResponse(Call<ResponseBody> call, Response<ResponseBody> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                if (!response.isSuccessful() || response.body() == null) return;
                try {
                    String trimmed = response.body().string().trim();
                    if (!(trimmed.startsWith("{") || trimmed.startsWith("["))) return;
                    JsonElement el = new JsonParser().parse(trimmed);
                    List<Task> remote = new ArrayList<>();
                    if (el.isJsonObject() && el.getAsJsonObject().has("tasks") && el.getAsJsonObject().get("tasks").isJsonArray()) {
                        for (JsonElement it : el.getAsJsonObject().getAsJsonArray("tasks")) {
                            remote.add(gson.fromJson(it, Task.class));
                        }
                    } else if (el.isJsonArray()) {
                        for (JsonElement it : el.getAsJsonArray()) {
                            remote.add(gson.fromJson(it, Task.class));
                        }
                    }
                    if (!remote.isEmpty() && taskList.isEmpty()) {
                        taskList.addAll(remote);
                        saveTasksLocally();
                        refreshTasksUi();
                    }
                } catch (Exception ignored) {}
            }

            @Override
            public void onFailure(Call<ResponseBody> call, Throwable t) {
                if (isAdded()) progressBar.setVisibility(View.GONE);
            }
        });
    }

    private void syncCreateTaskToServer(String title, String description, String priority, String dueDate) {
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", getUserId());
        body.put("title", title);
        body.put("description", description);
        body.put("priority", priority);
        body.put("due_date", dueDate);

        ApiService api = ApiClient.getClient().create(ApiService.class);
        api.createTask(body).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {}

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
        });
    }

    private void syncTaskStatusToServer(int taskId, String newStatus) {
        Map<String, Object> body = new HashMap<>();
        body.put("task_id", taskId);
        body.put("status", newStatus);

        ApiService api = ApiClient.getClient().create(ApiService.class);
        api.updateTaskStatus(body).enqueue(new Callback<Map<String, Object>>() {
            @Override
            public void onResponse(Call<Map<String, Object>> call, Response<Map<String, Object>> response) {}

            @Override
            public void onFailure(Call<Map<String, Object>> call, Throwable t) {}
        });
    }
}
