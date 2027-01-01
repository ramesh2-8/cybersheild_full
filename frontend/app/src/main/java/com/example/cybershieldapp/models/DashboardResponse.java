package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;

public class DashboardResponse {
    private boolean success;
    private String message;

    @SerializedName("user_name")
    private String userName;

    @SerializedName("dashboard")
    private DashboardData dashboardData;

    public boolean isSuccess() {
        return success;
    }

    public String getMessage() {
        return message;
    }

    public String getUserName() {
        return userName;
    }

    public DashboardData getDashboardData() {
        return dashboardData;
    }
}
