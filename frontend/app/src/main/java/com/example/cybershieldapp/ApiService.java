package com.example.cybershieldapp;

import com.example.cybershieldapp.models.ApiResponse;
import com.example.cybershieldapp.models.GetCasesResponse;
import com.example.cybershieldapp.models.GetEvidenceResponse;

import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.GET;
import retrofit2.http.Multipart;
import retrofit2.http.POST;
import retrofit2.http.Part;

import java.util.Map;

public interface ApiService {

    // Awareness endpoints
    @GET("get_awareness.php")
    Call<AwarenessResponse> getAwareness();

    @GET("get_live_alerts.php")
    Call<NewsResponse> getLiveAlerts();

    // Existing app endpoints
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

    @POST("get_evidence.php")
    Call<GetEvidenceResponse> getEvidence(@Body RequestBody body);

    @POST("get_cases.php")
    Call<GetCasesResponse> getCases(@Body Map<String, String> body);

    @POST("get_cases.php")
    retrofit2.Call<okhttp3.ResponseBody> getCasesRaw(@Body RequestBody body);

    // Tasks endpoints
    @GET("get_tasks.php")
    Call<java.util.Map<String, Object>> getTasks(@retrofit2.http.Query("user_id") int userId);

    @POST("create_task.php")
    Call<java.util.Map<String, Object>> createTask(@Body java.util.Map<String, Object> body);

    @GET("get_tasks.php")
    retrofit2.Call<okhttp3.ResponseBody> getTasksRaw(@retrofit2.http.Query("user_id") int userId);

    @POST("update_task_status.php")
    Call<java.util.Map<String, Object>> updateTaskStatus(@Body java.util.Map<String, Object> body);
}
