package com.example.cybershieldapp.api;

import retrofit2.Retrofit;

// Delegate to the network-configured Retrofit client to ensure consistent timeouts/logging
public class ApiClient {
    public static Retrofit getClient() {
        return com.example.cybershieldapp.network.ApiClient.getClient();
    }
}
