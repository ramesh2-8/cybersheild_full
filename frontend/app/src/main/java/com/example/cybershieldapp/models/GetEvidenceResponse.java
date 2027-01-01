package com.example.cybershieldapp.models;

import java.util.List;

public class GetEvidenceResponse {
    private boolean success;
    private List<Evidence> evidence;

    public boolean isSuccess() { return success; }
    public List<Evidence> getEvidence() { return evidence; }
}
