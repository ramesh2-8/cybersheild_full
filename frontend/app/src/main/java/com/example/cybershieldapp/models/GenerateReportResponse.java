package com.example.cybershieldapp.models;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class GenerateReportResponse {
    private boolean success;
    private Report report;

    public boolean isSuccess() { return success; }
    public Report getReport() { return report; }

    public static class Report {
        private List<CaseReport> cases;
        private List<com.example.cybershieldapp.Task> tasks;

        @SerializedName("case")
        private CaseModel singleCase;
        private List<Evidence> evidence;
        private List<Forensics> forensics;

        public List<CaseReport> getCases() { return cases; }
        public List<com.example.cybershieldapp.Task> getTasks() { return tasks; }
        public CaseModel getSingleCase() { return singleCase; }
        public List<Evidence> getEvidence() { return evidence; }
        public List<Forensics> getForensics() { return forensics; }
    }

    public static class CaseReport {
        @SerializedName("case")
        private CaseModel caseObj;
        private List<Evidence> evidence;
        private List<Forensics> forensics;

        public CaseModel getCase() { return caseObj; }
        public List<Evidence> getEvidence() { return evidence; }
        public List<Forensics> getForensics() { return forensics; }
    }
}
