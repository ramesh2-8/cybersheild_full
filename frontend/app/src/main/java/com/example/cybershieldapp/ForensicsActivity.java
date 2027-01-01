package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.MenuItem;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.view.GravityCompat;
import androidx.drawerlayout.widget.DrawerLayout;
import androidx.viewpager2.widget.ViewPager2;

import com.google.android.material.navigation.NavigationView;
import com.google.android.material.tabs.TabLayout;
import com.google.android.material.tabs.TabLayoutMediator;

public class ForensicsActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private DrawerLayout drawerLayout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forensics);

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

        TabLayout tabLayout = findViewById(R.id.tab_layout);
        ViewPager2 viewPager = findViewById(R.id.view_pager);

        ViewPagerAdapter adapter = new ViewPagerAdapter(this);
        viewPager.setAdapter(adapter);

        new TabLayoutMediator(tabLayout, viewPager,
                (tab, position) -> {
                    if (position == 0) {
                        tab.setText("Metadata Viewer");
                    } else {
                        tab.setText("DeepFake Image Detector");
                    }
                }).attach();

        NavigationHelper.setupBackToHome(this);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == R.id.nav_dashboard) {
            NavigationHelper.navigateToHome(this);
        } else if (item.getItemId() == R.id.nav_cases) {
            startActivity(new Intent(ForensicsActivity.this, CaseManagementActivity.class));
        } else if (item.getItemId() == R.id.nav_evidence) {
            startActivity(new Intent(ForensicsActivity.this, EvidenceActivity.class));
        } else if (item.getItemId() == R.id.nav_forensics) {
            // Do nothing, we are already on the forensics page.
        } else if (item.getItemId() == R.id.nav_awareness) {
            startActivity(new Intent(ForensicsActivity.this, AwarenessActivity.class));
        } else if (item.getItemId() == R.id.nav_tools) {
            startActivity(new Intent(ForensicsActivity.this, ToolsActivity.class));
        } else if (item.getItemId() == R.id.nav_reports) {
            startActivity(new Intent(ForensicsActivity.this, ReportActivity.class));
        } else if (item.getItemId() == R.id.nav_profile) {
            startActivity(new Intent(ForensicsActivity.this, ProfileActivity.class));
        } else if (item.getItemId() == R.id.nav_logout) {
            Intent intent = new Intent(ForensicsActivity.this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }

        drawerLayout.closeDrawer(GravityCompat.START);
        return true;
    }
}
