package com.example.cybershieldapp;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.cybershieldapp.models.ApiResponse;
import com.example.cybershieldapp.models.LoginRequest;
import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class LoginActivity extends AppCompatActivity {

    private EditText emailInput, passwordInput;
    private Button signInButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));

        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        signInButton = findViewById(R.id.sign_in_button);

        TextView signUpText = findViewById(R.id.sign_up_text);
        signUpText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, SignUpActivity.class));
            }
        });

        signInButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptLogin();
            }
        });

        TextView forgotPasswordText = findViewById(R.id.forgot_password_text);
        forgotPasswordText.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(LoginActivity.this, ForgotPasswordActivity.class));
            }
        });
    }

    private void attemptLogin() {
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Email and password are required", Toast.LENGTH_SHORT).show();
            return;
        }

        LoginRequest req = new LoginRequest(email, password);

        Retrofit retrofit = ApiClient.getClient();
        ApiService service = retrofit.create(ApiService.class);
        Call<ApiResponse> call = service.login(req);
        call.enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(LoginActivity.this, "Login failed: invalid response", Toast.LENGTH_SHORT).show();
                    return;
                }

                ApiResponse api = response.body();
                Toast.makeText(LoginActivity.this, api.getMessage(), Toast.LENGTH_SHORT).show();
                if (api.isSuccess()) {
                    if (api.getUser() != null) {
                        String loggedInName = api.getUser().getName() != null ? api.getUser().getName() : "";
                        String loggedInEmail = api.getUser().getEmail() != null ? api.getUser().getEmail() : email;
                        getSharedPreferences("prefs", MODE_PRIVATE)
                                .edit()
                                .putInt("user_id", api.getUser().getId())
                                .putString("full_name", loggedInName)
                                .putString("email", loggedInEmail)
                                .apply();
                    }
                    startActivity(new Intent(LoginActivity.this, DashboardActivity.class));
                    finish();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Toast.makeText(LoginActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}
