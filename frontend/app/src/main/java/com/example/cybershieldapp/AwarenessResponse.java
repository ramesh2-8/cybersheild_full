package com.example.cybershieldapp;

import java.util.ArrayList;

public class AwarenessResponse {
    boolean success;
    ArrayList<AwarenessModel> data;

    public boolean isSuccess() { return success; }
    public ArrayList<AwarenessModel> getData() { return data; }
}
