package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cybershieldapp.api.ApiClient;
import com.example.cybershieldapp.api.ApiService;
import com.example.cybershieldapp.model.CaseItem;
import com.example.cybershieldapp.model.GetCasesResponse;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CaseManagementActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_case_management);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(R.id.toolbar));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        Button createCaseButton = findViewById(R.id.create_case_button);
        createCaseButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CaseManagementActivity.this, CreateCaseActivity.class));
            }
        });

        Spinner statusSpinner = findViewById(R.id.status_spinner);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.status_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        statusSpinner.setAdapter(adapter);

        final android.widget.EditText searchInput = findViewById(R.id.search_input);
        androidx.recyclerview.widget.RecyclerView recyclerView = findViewById(R.id.cases_recycler_view);
        final android.view.View emptyLayout = findViewById(R.id.empty_state_layout);
        androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeCases = findViewById(R.id.swipe_cases);
        Button createFirst = findViewById(R.id.create_first_case_button);
        createFirst.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(CaseManagementActivity.this, CreateCaseActivity.class));
            }
        });

        final com.example.cybershieldapp.adapter.CaseAdapter caseAdapter = new com.example.cybershieldapp.adapter.CaseAdapter();
        recyclerView.setLayoutManager(new androidx.recyclerview.widget.LinearLayoutManager(this));
        recyclerView.setAdapter(caseAdapter);

        // click -> open details
        caseAdapter.setOnItemClickListener(item -> {
            Intent i = new Intent(CaseManagementActivity.this, CaseDetailActivity.class);
            i.putExtra("case_item", item);
            startActivity(i);
        });

        // Search action on keyboard
        searchInput.setOnEditorActionListener((v, actionId, event) -> {
            String search = searchInput.getText() != null ? searchInput.getText().toString().trim() : "";
            String status = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "all";
            fetchCases(status.equals("All Status") ? "all" : status.toLowerCase(), search, caseAdapter, recyclerView, emptyLayout, swipeCases);
            return true;
        });

        // Spinner change -> refetch
        statusSpinner.setOnItemSelectedListener(new android.widget.AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(android.widget.AdapterView<?> parent, View view, int position, long id) {
                String status = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "all";
                String search = searchInput.getText() != null ? searchInput.getText().toString().trim() : "";
                fetchCases(status.equals("All Status") ? "all" : status.toLowerCase(), search, caseAdapter, recyclerView, emptyLayout, swipeCases);
            }

            @Override
            public void onNothingSelected(android.widget.AdapterView<?> parent) { }
        });

        // pull-to-refresh
        swipeCases.setOnRefreshListener(() -> {
            String status = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "all";
            String search = searchInput.getText() != null ? searchInput.getText().toString().trim() : "";
            fetchCases(status.equals("All Status") ? "all" : status.toLowerCase(), search, caseAdapter, recyclerView, emptyLayout, swipeCases);
        });

        // Initial load
        fetchCases("all", "", caseAdapter, recyclerView, emptyLayout, swipeCases);

        // Debounce for search input: also listen for text changes
        final android.os.Handler handler = new android.os.Handler(android.os.Looper.getMainLooper());
        final Runnable[] work = new Runnable[1];
        searchInput.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(android.text.Editable s) {
                if (work[0] != null) handler.removeCallbacks(work[0]);
                work[0] = () -> {
                    String search = s != null ? s.toString().trim() : "";
                    String status = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "all";
                    fetchCases(status.equals("All Status") ? "all" : status.toLowerCase(), search, caseAdapter, recyclerView, emptyLayout, swipeCases);
                };
                handler.postDelayed(work[0], 500);
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        // refresh the list when returning (uses existing UI values)
        androidx.recyclerview.widget.RecyclerView recyclerView = findViewById(R.id.cases_recycler_view);
        final android.view.View emptyLayout = findViewById(R.id.empty_state_layout);
        final com.example.cybershieldapp.adapter.CaseAdapter adapter = (com.example.cybershieldapp.adapter.CaseAdapter) recyclerView.getAdapter();
        android.widget.Spinner statusSpinner = findViewById(R.id.status_spinner);
        android.widget.EditText searchInput = findViewById(R.id.search_input);
        androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipeCases = findViewById(R.id.swipe_cases);
        if (adapter != null) {
            String status = statusSpinner.getSelectedItem() != null ? statusSpinner.getSelectedItem().toString() : "all";
            String search = searchInput.getText() != null ? searchInput.getText().toString().trim() : "";
            fetchCases(status.equals("All Status") ? "all" : status.toLowerCase(), search, adapter, recyclerView, emptyLayout, swipeCases);
        }
    }

    private void fetchCases(String status, String search, com.example.cybershieldapp.adapter.CaseAdapter adapter, androidx.recyclerview.widget.RecyclerView recyclerView, android.view.View emptyLayout, androidx.swiperefreshlayout.widget.SwipeRefreshLayout swipe) {
        ApiService service = ApiClient.getClient().create(ApiService.class);
        Map<String, Object> body = new HashMap<>();
        body.put("user_id", 1);
        body.put("status", status);
        if (search != null && !search.isEmpty()) body.put("search", search);

        if (swipe != null) swipe.setRefreshing(true);

        Call<GetCasesResponse> call = service.getCases(body);
        call.enqueue(new Callback<GetCasesResponse>() {
            @Override
            public void onResponse(Call<GetCasesResponse> call, Response<GetCasesResponse> response) {
                if (swipe != null) swipe.setRefreshing(false);
                if (response.isSuccessful() && response.body() != null && response.body().success) {
                    java.util.List<CaseItem> cases = response.body().cases;
                    int count = (cases != null) ? cases.size() : 0;
                    if (count > 0) {
                        adapter.setItems(cases);
                        recyclerView.setVisibility(View.VISIBLE);
                        emptyLayout.setVisibility(View.GONE);
                    } else {
                        adapter.setItems(null);
                        recyclerView.setVisibility(View.GONE);
                        emptyLayout.setVisibility(View.VISIBLE);
                    }

                    // update counts in SharedPreferences for Dashboard
                    int openCount = 0;
                    if (cases != null) {
                        for (CaseItem c : cases) {
                            if (c.status != null && c.status.equalsIgnoreCase("open")) openCount++;
                        }
                    }
                    getSharedPreferences("prefs", MODE_PRIVATE).edit()
                            .putInt("total_cases", count)
                            .putInt("open_cases", openCount)
                            .apply();

                    Toast.makeText(CaseManagementActivity.this, "Loaded " + count + " cases", Toast.LENGTH_SHORT).show();
                } else {
                    Toast.makeText(CaseManagementActivity.this, "Failed to load cases", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<GetCasesResponse> call, Throwable t) {
                if (swipe != null) swipe.setRefreshing(false);
                Toast.makeText(CaseManagementActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });
    }
}
