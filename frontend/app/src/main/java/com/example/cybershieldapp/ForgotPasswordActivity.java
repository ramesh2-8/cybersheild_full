package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import android.util.Log;
import com.example.cybershieldapp.models.ForgotPasswordRequest;
import com.example.cybershieldapp.models.ForgotPasswordResponse;
import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;
import com.google.gson.Gson;
import com.google.android.material.textfield.TextInputEditText;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ForgotPasswordActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));

        final TextInputEditText emailEdit = findViewById(R.id.email_edit_text);
        final TextInputEditText newPasswordEdit = findViewById(R.id.new_password_edit_text);
        final Button resetPasswordButton = findViewById(R.id.reset_password_button);

        resetPasswordButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String email = emailEdit.getText() != null ? emailEdit.getText().toString().trim() : "";
                String newPassword = newPasswordEdit.getText() != null ? newPasswordEdit.getText().toString() : "";

                if (TextUtils.isEmpty(email)) {
                    emailEdit.setError("Email is required");
                    return;
                }
                if (TextUtils.isEmpty(newPassword)) {
                    newPasswordEdit.setError("New password is required");
                    return;
                }

                resetPasswordButton.setEnabled(false);

                ApiService api = ApiClient.getClient().create(ApiService.class);
                ForgotPasswordRequest request = new ForgotPasswordRequest(email, newPassword);

                // Debug: log the exact JSON payload being sent
                try {
                    String json = new Gson().toJson(request);
                    Log.d("ForgotPassword", "Request JSON: " + json);
                    Toast.makeText(ForgotPasswordActivity.this, "Request: " + json, Toast.LENGTH_SHORT).show();
                } catch (Exception e) {
                    Log.w("ForgotPassword", "Failed to serialize request", e);
                }
                Call<ForgotPasswordResponse> call = api.forgotPassword(request);
                call.enqueue(new Callback<ForgotPasswordResponse>() {
                    @Override
                    public void onResponse(Call<ForgotPasswordResponse> call, Response<ForgotPasswordResponse> response) {
                        resetPasswordButton.setEnabled(true);
                        if (response.isSuccessful() && response.body() != null) {
                            ForgotPasswordResponse body = response.body();
                            Toast.makeText(ForgotPasswordActivity.this, body.getMessage(), Toast.LENGTH_LONG).show();
                            if (body.isSuccess()) {
                                startActivity(new Intent(ForgotPasswordActivity.this, LoginActivity.class));
                                finish();
                            }
                        } else {
                            String err = "Server error";
                            try {
                                if (response.errorBody() != null) {
                                    err = response.errorBody().string();
                                }
                            } catch (Exception e) {
                                Log.w("ForgotPassword", "Error reading errorBody", e);
                            }
                            Log.d("ForgotPassword", "Server response not successful: " + err);
                            Toast.makeText(ForgotPasswordActivity.this, err, Toast.LENGTH_LONG).show();
                        }
                    }

                    @Override
                    public void onFailure(Call<ForgotPasswordResponse> call, Throwable t) {
                        resetPasswordButton.setEnabled(true);
                        Toast.makeText(ForgotPasswordActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }
}