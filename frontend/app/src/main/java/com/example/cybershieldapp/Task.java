package com.example.cybershieldapp;

public class Task {
    private int id;
    private String title;
    private String status;
    private String created_at;
    private String description;
    private String priority;
    private String due_date;

    public int getId() { return id; }
    public String getTitle() { return title; }
    public String getStatus() { return status; }
    public String getCreated_at() { return created_at; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getDue_date() { return due_date; }

    // Setters for Retrofit/Gson
    public void setId(int id) { this.id = id; }
    public void setTitle(String title) { this.title = title; }
    public void setStatus(String status) { this.status = status; }
    public void setCreated_at(String created_at) { this.created_at = created_at; }
    public void setDescription(String description) { this.description = description; }
    public void setPriority(String priority) { this.priority = priority; }
    public void setDue_date(String due_date) { this.due_date = due_date; }
}