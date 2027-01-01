package com.example.cybershieldapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.util.Log;
import android.view.MenuItem;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.google.android.material.navigation.NavigationView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;
import com.example.cybershieldapp.models.DashboardRequest;
import com.example.cybershieldapp.models.DashboardResponse;

import com.google.gson.Gson;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DashboardActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;
    private TextView userNameText;
    private TextView totalCasesText;
    private TextView openCasesText;
    private TextView evidenceItemsText;
    private TextView pendingTasksText;
    private SwipeRefreshLayout swipeDashboard;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_dashboard);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        NavigationHelper.applyStatusBarSafeArea(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        navigationView.setNavigationItemSelectedListener(this);

        userNameText = findViewById(R.id.user_name_text);
        totalCasesText = findViewById(R.id.total_cases_text);
        openCasesText = findViewById(R.id.open_cases_text);
        evidenceItemsText = findViewById(R.id.evidence_items_text);
        pendingTasksText = findViewById(R.id.pending_tasks_text);
        swipeDashboard = findViewById(R.id.swipe_dashboard);

        prefs = getSharedPreferences("prefs", MODE_PRIVATE);

        // show cached values immediately so UI isn't blank while network loads
        int cachedTotal = prefs.getInt("total_cases", -1);
        int cachedOpen = prefs.getInt("open_cases", -1);
        int cachedEvidence = prefs.getInt("evidence_items", -1);
        int cachedPending = prefs.getInt("pending_tasks", -1);
        if (cachedTotal >= 0) totalCasesText.setText(String.valueOf(cachedTotal));
        if (cachedOpen >= 0) openCasesText.setText(String.valueOf(cachedOpen));
        if (cachedEvidence >= 0) evidenceItemsText.setText(String.valueOf(cachedEvidence));
        if (cachedPending >= 0) pendingTasksText.setText(String.valueOf(cachedPending));

        swipeDashboard.setOnRefreshListener(() -> loadDashboard());

        loadDashboard();

        ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(this, drawerLayout, toolbar, R.string.navigation_drawer_open, R.string.navigation_drawer_close);
        toggle.getDrawerArrowDrawable().setColor(android.graphics.Color.WHITE);
        drawerLayout.addDrawerListener(toggle);
        toggle.syncState();

        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (drawerLayout.isDrawerOpen(GravityCompat.START)) {
                    drawerLayout.closeDrawer(GravityCompat.START);
                } else {
                    setEnabled(false);
                    getOnBackPressedDispatcher().onBackPressed();
                }
            }
        });
    }

    private void loadDashboard() {
        int userId = getSharedPreferences("prefs", MODE_PRIVATE).getInt("user_id", 0);
        if (userId == 0) {
            // Not logged in — continue and request global totals (user_id = 0)
            Toast.makeText(this, "Not logged in — showing global totals", Toast.LENGTH_SHORT).show();
        }

        // show refreshing indicator while loading
        if (swipeDashboard != null && !swipeDashboard.isRefreshing()) swipeDashboard.setRefreshing(true);

        ApiService api = ApiClient.getClient().create(ApiService.class);
        // Request global dashboard totals across all users by sending user_id = 0
        DashboardRequest req = new DashboardRequest("0");
        Call<DashboardResponse> call = api.dashboard(req);
        call.enqueue(new Callback<DashboardResponse>() {
            @Override
            public void onResponse(Call<DashboardResponse> call, Response<DashboardResponse> response) {
                try {
                    Log.d("Dashboard", "HTTP code: " + response.code());
                    if (response.body() != null) {
                        Gson gson = new Gson();
                        Log.d("Dashboard", "Response body: " + gson.toJson(response.body()));
                    } else {
                        try {
                            if (response.errorBody() != null) Log.d("Dashboard", "Error body: " + response.errorBody().string());
                        } catch (Exception e) { Log.w("Dashboard", "error reading errorBody", e); }
                    }
                    if (response.isSuccessful() && response.body() != null) {
                    DashboardResponse body = response.body();
                    if (body.isSuccess()) {
                        userNameText.setText("Welcome back, " + body.getUserName());
                        if (body.getDashboardData() != null) {
                            totalCasesText.setText(String.valueOf(body.getDashboardData().getTotalCases()));
                            openCasesText.setText(String.valueOf(body.getDashboardData().getOpenCases()));
                            evidenceItemsText.setText(String.valueOf(body.getDashboardData().getEvidenceItems()));
                            pendingTasksText.setText(String.valueOf(body.getDashboardData().getPendingTasks()));
                                // persist counts for quick display next time
                                prefs.edit()
                                        .putInt("total_cases", body.getDashboardData().getTotalCases())
                                        .putInt("open_cases", body.getDashboardData().getOpenCases())
                                        .putInt("evidence_items", body.getDashboardData().getEvidenceItems())
                                        .putInt("pending_tasks", body.getDashboardData().getPendingTasks())
                                        .apply();
                        }
                    } else {
                        Toast.makeText(DashboardActivity.this, body.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                    } else {
                        String err = "Server error";
                        try {
                            if (response.errorBody() != null) err = response.errorBody().string();
                        } catch (Exception e) { Log.w("Dashboard", "error reading body", e); }
                        Log.d("Dashboard", "Non-success response: " + err);
                        Toast.makeText(DashboardActivity.this, "Server error", Toast.LENGTH_SHORT).show();
                    }
                } finally {
                    if (swipeDashboard != null && swipeDashboard.isRefreshing()) swipeDashboard.setRefreshing(false);
                }
            }

            @Override
            public void onFailure(Call<DashboardResponse> call, Throwable t) {
                Log.w("Dashboard", "Network failure", t);
                if (swipeDashboard != null && swipeDashboard.isRefreshing()) swipeDashboard.setRefreshing(false);
                Toast.makeText(DashboardActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        // Handle navigation view item clicks here.
        if (item.getItemId() == R.id.nav_dashboard) {
            // Do nothing, we are already on the dashboard.
        } else if (item.getItemId() == R.id.nav_cases) {
            startActivity(new Intent(DashboardActivity.this, CaseManagementActivity.class));
        } else if (item.getItemId() == R.id.nav_evidence) {
            startActivity(new Intent(DashboardActivity.this, EvidenceActivity.class));
        } else if (item.getItemId() == R.id.nav_forensics) {
            startActivity(new Intent(DashboardActivity.this, ForensicsActivity.class));
        } else if (item.getItemId() == R.id.nav_awareness) {
            startActivity(new Intent(DashboardActivity.this, AwarenessActivity.class));
        } else if (item.getItemId() == R.id.nav_tools) {
            startActivity(new Intent(DashboardActivity.this, ToolsActivity.class));
        } else if (item.getItemId() == R.id.nav_reports) {
            startActivity(new Intent(DashboardActivity.this, ReportActivity.class));
        } else if (item.getItemId() == R.id.nav_profile) {
            startActivity(new Intent(DashboardActivity.this, ProfileActivity.class));
        } else if (item.getItemId() == R.id.nav_logout) {
            Intent intent = new Intent(DashboardActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}
