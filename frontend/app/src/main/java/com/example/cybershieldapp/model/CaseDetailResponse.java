package com.example.cybershieldapp.model;

import com.google.gson.annotations.SerializedName;

public class CaseDetailResponse {
    public boolean success;
    @SerializedName("case")
    public CaseDetail _case;
}
