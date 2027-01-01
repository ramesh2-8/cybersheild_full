package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;

public class DashboardData {
    @SerializedName("total_cases")
    private int totalCases;

    @SerializedName("open_cases")
    private int openCases;

    @SerializedName("evidence_items")
    private int evidenceItems;

    @SerializedName("pending_tasks")
    private int pendingTasks;

    @SerializedName("pending_cases")
    private int pendingCases;

    public int getTotalCases() {
        return totalCases;
    }

    public int getOpenCases() {
        return openCases;
    }

    public int getEvidenceItems() {
        return evidenceItems;
    }

    public int getPendingTasks() {
        return pendingTasks;
    }

    public int getPendingCases() {
        return pendingCases;
    }
}
