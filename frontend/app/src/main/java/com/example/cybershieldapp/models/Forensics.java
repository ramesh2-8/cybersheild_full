package com.example.cybershieldapp.models;

public class Forensics {
    private int id;
    private String tool_type;
    private String file_path;
    private Object analysis_result;
    private double confidence_score;
    private String created_at;

    public int getId() { return id; }
    public String getTool_type() { return tool_type; }
    public String getFile_path() { return file_path; }
    public Object getAnalysis_result() { return analysis_result; }
    public double getConfidence_score() { return confidence_score; }
    public String getCreated_at() { return created_at; }
}
