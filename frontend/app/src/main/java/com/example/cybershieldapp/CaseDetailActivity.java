package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cybershieldapp.api.ApiClient;
import com.example.cybershieldapp.api.ApiService;
import com.example.cybershieldapp.model.ApiResponse;
import com.example.cybershieldapp.model.CaseDetail;
import com.example.cybershieldapp.model.CaseDetailResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaseDetailActivity extends AppCompatActivity {

    private int caseId = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_case_detail);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        TextView title = findViewById(R.id.detail_title);
        TextView suspect = findViewById(R.id.detail_suspect);
        TextView victim = findViewById(R.id.detail_victim);
        TextView priority = findViewById(R.id.detail_priority);
        TextView description = findViewById(R.id.detail_description);
        Spinner statusSelector = findViewById(R.id.status_selector);
        Button updateBtn = findViewById(R.id.update_status_button);
        TextView created = findViewById(R.id.detail_created_at);

        // prepare status spinner
        String[] statuses = new String[]{"Open", "Pending", "Closed"};
        ArrayAdapter<String> stAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, statuses);
        stAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSelector.setAdapter(stAdapter);

        // retrieve case id from intent (support passing CaseItem or case_id)
        if (getIntent() != null) {
            if (getIntent().hasExtra("case_item")) {
                Object obj = getIntent().getSerializableExtra("case_item");
                if (obj instanceof com.example.cybershieldapp.model.CaseItem) {
                    com.example.cybershieldapp.model.CaseItem ci = (com.example.cybershieldapp.model.CaseItem) obj;
                    caseId = ci.id;
                }
            }
            if (caseId == 0 && getIntent().hasExtra("case_id")) {
                caseId = getIntent().getIntExtra("case_id", 0);
            }
        }

        if (caseId == 0) {
            Toast.makeText(this, "Invalid case", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        // fetch full details
        ApiService api = ApiClient.getClient().create(ApiService.class);
        Map<String, Object> body = new HashMap<>();
        body.put("case_id", caseId);
        Call<CaseDetailResponse> call = api.getCase(body);
        call.enqueue(new Callback<CaseDetailResponse>() {
            @Override
            public void onResponse(Call<CaseDetailResponse> call, Response<CaseDetailResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    CaseDetail c = response.body()._case;
                    if (c != null) {
                        title.setText(c.case_title != null ? c.case_title : "-");
                        suspect.setText(c.suspect_name != null ? c.suspect_name : "-");
                        victim.setText(c.victim_name != null ? c.victim_name : "-");
                        priority.setText(c.priority != null ? c.priority : "-");
                        description.setText(c.description != null ? c.description : "-");
                        created.setText(c.created_at != null ? c.created_at : "-");
                        // set spinner selection
                        for (int i=0;i<statuses.length;i++) if (statuses[i].equalsIgnoreCase(c.status)) { statusSelector.setSelection(i); break; }
                    }
                } else {
                    Toast.makeText(CaseDetailActivity.this, "Failed to load case", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<CaseDetailResponse> call, Throwable t) {
                Toast.makeText(CaseDetailActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        updateBtn.setOnClickListener(v -> {
            String sel = (String) statusSelector.getSelectedItem();
            Map<String, Object> b = new HashMap<>();
            b.put("case_id", caseId);
            b.put("status", sel != null ? sel.toLowerCase() : "open");
            Call<ApiResponse> upd = api.updateCaseStatus(b);
            upd.enqueue(new Callback<ApiResponse>() {
                @Override
                public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().success) {
                        Toast.makeText(CaseDetailActivity.this, "Status updated", Toast.LENGTH_SHORT).show();
                        setResult(RESULT_OK);
                        finish();
                    } else {
                        String msg = response.body() != null ? response.body().message : "Failed to update";
                        Toast.makeText(CaseDetailActivity.this, msg, Toast.LENGTH_SHORT).show();
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse> call, Throwable t) {
                    Toast.makeText(CaseDetailActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                }
            });
        });
    }
}
