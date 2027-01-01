package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;

public class DashboardRequest {
    @SerializedName("user_id")
    private String userId;

    public DashboardRequest(String userId) {
        this.userId = userId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }
}
