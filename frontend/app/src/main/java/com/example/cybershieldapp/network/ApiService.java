package com.example.cybershieldapp.network;

import com.example.cybershieldapp.models.ApiResponse;
import com.example.cybershieldapp.models.DashboardRequest;
import com.example.cybershieldapp.models.DashboardResponse;
import com.example.cybershieldapp.models.ForgotPasswordRequest;
import com.example.cybershieldapp.models.ForgotPasswordResponse;
import com.example.cybershieldapp.models.GetCasesResponse;
import com.example.cybershieldapp.models.LoginRequest;
import com.example.cybershieldapp.models.SignupRequest;
import java.util.Map;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.Headers;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

public interface ApiService {
    @Headers("Content-Type: application/json")
    @POST("forgot_password.php")
    Call<ForgotPasswordResponse> forgotPassword(@Body ForgotPasswordRequest request);

    @POST("signup.php")
    Call<ApiResponse> signup(@Body SignupRequest body);

    @POST("login.php")
    Call<ApiResponse> login(@Body LoginRequest body);

    @Headers("Content-Type: application/json")
    @POST("dashboard.php")
    Call<DashboardResponse> dashboard(@Body DashboardRequest body);

    @Multipart
    @POST("upload_evidence.php")
    Call<ApiResponse> uploadEvidence(
            @Part("user_id") RequestBody userId,
            @Part("case_id") RequestBody caseId,
            @Part("evidence_name") RequestBody evidenceName,
            @Part("evidence_type") RequestBody evidenceType,
            @Part("description") RequestBody description,
            @Part MultipartBody.Part file
    );

  @POST("get_cases.php")
Call<GetCasesResponse> getCases(@Body Map<String, String> body);

  @POST("generate_report.php")
  Call<com.example.cybershieldapp.models.GenerateReportResponse> generateReport(@Body Map<String, String> body);

  @POST("get_evidence.php")
  Call<com.example.cybershieldapp.models.GetEvidenceResponse> getEvidence(@Body Map<String, String> body);

    @Headers("Content-Type: application/json")
    @POST("update_profile.php")
    Call<com.example.cybershieldapp.models.ApiResponse> updateProfile(@Body Map<String, String> body);

}
