package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;

public class EvidenceActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private RecyclerView evidenceRecyclerView;
    private com.example.cybershieldapp.adapters.EvidenceAdapter evidenceAdapter;
    private EditText searchEditText;
    private LinearLayout placeholderLayout;
    private TextView placeholderText;
    private androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeRefresh;
    private final Handler searchHandler = new Handler();
    private Runnable searchRunnable;
    private int currentCaseId = -1;
    private java.util.List<Integer> caseIds = new java.util.ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evidence);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        NavigationHelper.applyStatusBarSafeArea(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        toggle.getDrawerArrowDrawable().setColor(android.graphics.Color.WHITE);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        NavigationHelper.setupBackToHome(this);

        Button uploadEvidenceButton = findViewById(R.id.upload_evidence_button);
        uploadEvidenceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(EvidenceActivity.this, UploadEvidenceActivity.class));
            }
        });

        Button uploadYourFirstEvidenceButton = findViewById(R.id.upload_your_first_evidence_button);
        uploadYourFirstEvidenceButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(EvidenceActivity.this, UploadEvidenceActivity.class));
            }
        });

        // RecyclerView and search
        evidenceRecyclerView = findViewById(R.id.evidence_recycler_view);
        evidenceAdapter = new com.example.cybershieldapp.adapters.EvidenceAdapter();
        evidenceRecyclerView.setLayoutManager(new LinearLayoutManager(this));
        evidenceRecyclerView.setAdapter(evidenceAdapter);
        evidenceAdapter.setOnItemClickListener(evidence -> {
            android.content.Intent i = new android.content.Intent(EvidenceActivity.this, EvidenceDetailActivity.class);
            i.putExtra(EvidenceDetailActivity.EXTRA_EVIDENCE, evidence);
            startActivity(i);
        });

        searchEditText = findViewById(R.id.search_evidence_edittext);
        placeholderLayout = findViewById(R.id.placeholder_layout);
        placeholderText = findViewById(R.id.placeholder_text);
        swipeRefresh = findViewById(R.id.swipe_refresh);

        swipeRefresh.setOnRefreshListener(() -> {
            String q = searchEditText.getText() != null ? searchEditText.getText().toString() : "";
            fetchAllEvidence(q);
        });

        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }
            @Override public void afterTextChanged(Editable s) {
                final String q = s.toString();
                if (searchRunnable != null) searchHandler.removeCallbacks(searchRunnable);
                searchRunnable = () -> fetchAllEvidence(q);
                searchHandler.postDelayed(searchRunnable, 500);
            }
        });

        fetchCasesAndLoadEvidence();
    }

    private void fetchCasesAndLoadEvidence() {
        // Reuse getCases to obtain a case_id; use first case if available
        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        java.util.HashMap<String, String> body = new java.util.HashMap<>();
        body.put("user_id", "1");

        apiService.getCases(body).enqueue(new retrofit2.Callback<com.example.cybershieldapp.models.GetCasesResponse>() {
            @Override
            public void onResponse(retrofit2.Call<com.example.cybershieldapp.models.GetCasesResponse> call, retrofit2.Response<com.example.cybershieldapp.models.GetCasesResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    java.util.List<com.example.cybershieldapp.models.CaseModel> cases = response.body().getCases();
                    if (cases != null && !cases.isEmpty()) {
                        caseIds.clear();
                        for (com.example.cybershieldapp.models.CaseModel c : cases) {
                            caseIds.add(c.getId());
                        }
                        fetchAllEvidence("");
                        return;
                    }
                }
                // no cases -> show placeholder
                showPlaceholder();
            }

            @Override
            public void onFailure(retrofit2.Call<com.example.cybershieldapp.models.GetCasesResponse> call, Throwable t) {
                showPlaceholder();
            }
        });
    }

    private void fetchAllEvidence(String search) {
        if (caseIds == null || caseIds.isEmpty()) {
            showPlaceholder();
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
            return;
        }

        if (swipeRefresh != null && !swipeRefresh.isRefreshing()) swipeRefresh.setRefreshing(true);

        ApiService apiService = ApiClient.getClient().create(ApiService.class);
        java.util.Map<Integer, com.example.cybershieldapp.models.Evidence> combined = new java.util.HashMap<>();
        final int[] remaining = { caseIds.size() };

        for (Integer cid : caseIds) {
            java.util.HashMap<String, String> body = new java.util.HashMap<>();
            body.put("case_id", String.valueOf(cid));
            body.put("search", search != null ? search : "");

            apiService.getEvidence(body).enqueue(new retrofit2.Callback<com.example.cybershieldapp.models.GetEvidenceResponse>() {
                @Override
                public void onResponse(retrofit2.Call<com.example.cybershieldapp.models.GetEvidenceResponse> call, retrofit2.Response<com.example.cybershieldapp.models.GetEvidenceResponse> response) {
                    if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                        java.util.List<com.example.cybershieldapp.models.Evidence> list = response.body().getEvidence();
                        if (list != null) {
                            for (com.example.cybershieldapp.models.Evidence e : list) {
                                combined.put(e.getId(), e);
                            }
                        }
                    }
                    remaining[0] = remaining[0] - 1;
                    if (remaining[0] <= 0) {
                        updateEvidenceFromMap(combined);
                    }
                }

                @Override
                public void onFailure(retrofit2.Call<com.example.cybershieldapp.models.GetEvidenceResponse> call, Throwable t) {
                    remaining[0] = remaining[0] - 1;
                    if (remaining[0] <= 0) updateEvidenceFromMap(combined);
                }
            });
        }
    }

    private void updateEvidenceFromMap(java.util.Map<Integer, com.example.cybershieldapp.models.Evidence> map) {
        java.util.List<com.example.cybershieldapp.models.Evidence> out = new java.util.ArrayList<>(map.values());
        // sort by uploaded_at desc if available
        out.sort((a, b) -> {
            String da = a.getUploaded_at();
            String db = b.getUploaded_at();
            if (da == null && db == null) return 0;
            if (da == null) return 1;
            if (db == null) return -1;
            return db.compareTo(da);
        });

        if (out.isEmpty()) {
            evidenceAdapter.setItems(null);
            evidenceRecyclerView.setVisibility(View.GONE);
            placeholderLayout.setVisibility(View.VISIBLE);
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        } else {
            evidenceAdapter.setItems(out);
            evidenceRecyclerView.setVisibility(View.VISIBLE);
            placeholderLayout.setVisibility(View.GONE);
            if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
        }
    }

    private void showPlaceholder() {
        evidenceRecyclerView.setVisibility(View.GONE);
        placeholderLayout.setVisibility(View.VISIBLE);
        if (swipeRefresh != null) swipeRefresh.setRefreshing(false);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        // Handle navigation view item clicks here.
        if (item.getItemId() == R.id.nav_dashboard) {
            NavigationHelper.navigateToHome(this);
        } else if (item.getItemId() == R.id.nav_cases) {
            startActivity(new Intent(EvidenceActivity.this, CaseManagementActivity.class));
        } else if (item.getItemId() == R.id.nav_evidence) {
            // Do nothing, we are already on the evidence page.
        } else if (item.getItemId() == R.id.nav_forensics) {
            startActivity(new Intent(EvidenceActivity.this, ForensicsActivity.class));
        } else if (item.getItemId() == R.id.nav_awareness) {
            startActivity(new Intent(EvidenceActivity.this, AwarenessActivity.class));
        } else if (item.getItemId() == R.id.nav_tools) {
            startActivity(new Intent(EvidenceActivity.this, ToolsActivity.class));
        } else if (item.getItemId() == R.id.nav_reports) {
            startActivity(new Intent(EvidenceActivity.this, ReportActivity.class));
        } else if (item.getItemId() == R.id.nav_profile) {
            startActivity(new Intent(EvidenceActivity.this, ProfileActivity.class));
        } else if (item.getItemId() == R.id.nav_logout) {
            Intent intent = new Intent(EvidenceActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}
