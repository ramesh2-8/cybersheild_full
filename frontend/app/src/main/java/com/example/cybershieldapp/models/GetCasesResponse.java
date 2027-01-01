package com.example.cybershieldapp.models;

import java.util.List;

public class GetCasesResponse {
    private boolean success;
    private List<CaseModel> cases;

    public boolean isSuccess() {
        return success;
    }

    public List<CaseModel> getCases() {
        return cases;
    }
}
