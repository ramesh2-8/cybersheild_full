package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;

public class User {
    private int id;
    @SerializedName(value = "name", alternate = {"full_name"})
    private String name;
    private String email;

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }
}
