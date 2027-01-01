package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;

public class SignupRequest {
    @SerializedName("full_name")
    private String fullName;

    private String email;

    private String password;

    public SignupRequest(String fullName, String email, String password) {
        this.fullName = fullName;
        this.email = email;
        this.password = password;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPassword() {
        return password;
    }
}
