package com.example.cybershieldapp.api;

import com.example.cybershieldapp.model.ApiResponse;
import com.example.cybershieldapp.model.CaseItem;
import com.example.cybershieldapp.model.GetCasesResponse;

import java.util.Map;

import retrofit2.Call;
import retrofit2.http.Body;
import retrofit2.http.POST;

public interface ApiService {

    @POST("create_case.php")
    Call<ApiResponse> createCase(@Body Map<String, Object> body);

    @POST("get_cases.php")
    Call<GetCasesResponse> getCases(@Body Map<String, Object> body);

    @POST("get_case.php")
    Call<com.example.cybershieldapp.model.CaseDetailResponse> getCase(@Body Map<String, Object> body);

    @POST("update_case_status.php")
    Call<ApiResponse> updateCaseStatus(@Body Map<String, Object> body);

}
