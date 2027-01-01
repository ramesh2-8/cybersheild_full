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
import com.example.cybershieldapp.models.SignupRequest;
import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;
import retrofit2.Retrofit;

public class SignUpActivity extends AppCompatActivity {

    private EditText fullNameInput, emailInput, passwordInput;
    private Button signUpButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_sign_up);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));

        fullNameInput = findViewById(R.id.full_name_input);
        emailInput = findViewById(R.id.email_input);
        passwordInput = findViewById(R.id.password_input);
        signUpButton = findViewById(R.id.sign_up_button);

        TextView already = findViewById(R.id.already_account);
        already.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
                finish();
            }
        });

        signUpButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                attemptSignup();
            }
        });
    }

    private void attemptSignup() {
        String fullName = fullNameInput.getText().toString().trim();
        String email = emailInput.getText().toString().trim();
        String password = passwordInput.getText().toString();

        if (fullName.isEmpty() || email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
            return;
        }

        SignupRequest req = new SignupRequest(fullName, email, password);

        Retrofit retrofit = ApiClient.getClient();
        ApiService service = retrofit.create(ApiService.class);
        Call<ApiResponse> call = service.signup(req);
        call.enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (!response.isSuccessful() || response.body() == null) {
                    Toast.makeText(SignUpActivity.this, "Signup failed: invalid response", Toast.LENGTH_SHORT).show();
                    return;
                }

                ApiResponse api = response.body();
                Toast.makeText(SignUpActivity.this, api.getMessage(), Toast.LENGTH_SHORT).show();
                if (api.isSuccess()) {
                    getSharedPreferences("prefs", MODE_PRIVATE)
                            .edit()
                            .putString("full_name", fullName)
                            .putString("email", email)
                            .apply();
                    startActivity(new Intent(SignUpActivity.this, LoginActivity.class));
                    finish();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                Toast.makeText(SignUpActivity.this, "Network error: " + t.getMessage(), Toast.LENGTH_LONG).show();
            }
        });
    }
}