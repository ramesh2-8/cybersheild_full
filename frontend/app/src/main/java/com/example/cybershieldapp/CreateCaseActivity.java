package com.example.cybershieldapp;

import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cybershieldapp.api.ApiClient;
import com.example.cybershieldapp.api.ApiService;
import com.example.cybershieldapp.model.ApiResponse;
import com.google.android.material.textfield.TextInputEditText;

import java.util.HashMap;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class CreateCaseActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_create_case);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        Spinner prioritySpinner = findViewById(R.id.priority_spinner);
        ArrayAdapter<CharSequence> adapter = ArrayAdapter.createFromResource(this,
                R.array.priority_array, android.R.layout.simple_spinner_item);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        prioritySpinner.setAdapter(adapter);

        final TextInputEditText titleInput = findViewById(R.id.title_input);
        final TextInputEditText suspectInput = findViewById(R.id.suspect_input);
        final TextInputEditText victimInput = findViewById(R.id.victim_input);
        final TextInputEditText descriptionInput = findViewById(R.id.description_input);

        Button createButton = findViewById(R.id.create_button);
        Button cancelButton = findViewById(R.id.cancel_button);

        cancelButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        createButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String title = titleInput.getText() != null ? titleInput.getText().toString().trim() : "";
                String suspect = suspectInput.getText() != null ? suspectInput.getText().toString().trim() : "";
                String victim = victimInput.getText() != null ? victimInput.getText().toString().trim() : "";
                String priority = prioritySpinner.getSelectedItem() != null ? prioritySpinner.getSelectedItem().toString() : "Low";
                String description = descriptionInput.getText() != null ? descriptionInput.getText().toString().trim() : "";

                if (title.isEmpty() || description.isEmpty()) {
                    Toast.makeText(CreateCaseActivity.this, "Please fill required fields", Toast.LENGTH_SHORT).show();
                    return;
                }

                // Build request body. Replace user_id with actual logged-in user id as needed.
                Map<String, Object> body = new HashMap<>();
                body.put("user_id", 1);
                body.put("case_title", title);
                body.put("suspect_name", suspect);
                body.put("victim_name", victim);
                body.put("priority", priority);
                body.put("description", description);

                ApiService service = ApiClient.getClient().create(ApiService.class);
                Call<ApiResponse> call = service.createCase(body);
                call.enqueue(new Callback<ApiResponse>() {
                    @Override
                    public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null && response.body().success) {
                            Toast.makeText(CreateCaseActivity.this, "Case created", Toast.LENGTH_SHORT).show();
                            finish();
                        } else {
                            String msg = (response.body() != null) ? response.body().message : "Failed to create case";
                            Toast.makeText(CreateCaseActivity.this, msg, Toast.LENGTH_SHORT).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ApiResponse> call, Throwable t) {
                        Toast.makeText(CreateCaseActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                });
            }
        });
    }
}
