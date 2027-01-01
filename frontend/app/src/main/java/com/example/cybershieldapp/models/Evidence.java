package com.example.cybershieldapp.models;

import java.io.Serializable;

public class Evidence implements Serializable {
    private int id;
    private String evidence_name;
    private String evidence_type;
    private String file_path;
    private String description;
    private String uploaded_at;

    public int getId() { return id; }
    public String getEvidence_name() { return evidence_name; }
    public String getEvidence_type() { return evidence_type; }
    public String getFile_path() { return file_path; }
    public String getDescription() { return description; }
    public String getUploaded_at() { return uploaded_at; }
}
