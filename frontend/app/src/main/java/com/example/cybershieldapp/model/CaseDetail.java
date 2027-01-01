package com.example.cybershieldapp.model;

import java.io.Serializable;

public class CaseDetail implements Serializable {
    public int id;
    public int user_id;
    public String case_title;
    public String suspect_name;
    public String victim_name;
    public String priority;
    public String description;
    public String status;
    public String created_at;
}
