package com.example.cybershieldapp;

import android.os.Bundle;
import android.util.Log;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class AwarenessActivity extends AppCompatActivity {

    RecyclerView awarenessRecycler;
    AwarenessAdapter adapter;
    ArrayList<AwarenessModel> list = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_awareness);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(R.id.toolbar));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        awarenessRecycler = findViewById(R.id.awarenessRecycler);

        awarenessRecycler.setLayoutManager(new LinearLayoutManager(this));
        awarenessRecycler.setNestedScrollingEnabled(false);

        adapter = new AwarenessAdapter(this, list);
        awarenessRecycler.setAdapter(adapter);

        fetchAwareness();
    }

    private void fetchAwareness() {
        ApiService api = ApiClient.getClient().create(ApiService.class);

        api.getAwareness().enqueue(new Callback<AwarenessResponse>() {
            @Override
            public void onResponse(Call<AwarenessResponse> call, Response<AwarenessResponse> response) {
                if (response.isSuccessful() && response.body() != null) {
                    list.clear();
                    list.addAll(response.body().getData());
                    adapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<AwarenessResponse> call, Throwable t) {
                Log.e("AWARENESS_ERROR", t.getMessage());
            }
        });
    }
}
