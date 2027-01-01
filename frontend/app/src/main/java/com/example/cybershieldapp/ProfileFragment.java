package com.example.cybershieldapp;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.cybershieldapp.models.ApiResponse;
import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;

import org.json.JSONObject;

import java.io.BufferedInputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ProfileFragment extends Fragment {

    private static final String TAG = "ProfileFragment";

    private ImageView profileImage;
    private TextView tvInitials;
    private EditText nameEditText, emailEditText, phoneEditText;
    private Button saveButton;
    private TextView profileNameText, profileEmailText;
    private ProgressBar progressBar;

    private int userId = 0;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null && isAdded()) {
                    saveAndDisplayProfilePhoto(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);

        profileImage = view.findViewById(R.id.profile_image);
        tvInitials = view.findViewById(R.id.tv_profile_initials);
        ImageView editProfileImageButton = view.findViewById(R.id.edit_profile_image_button);
        progressBar = view.findViewById(R.id.profile_progress_bar);

        nameEditText = view.findViewById(R.id.name_edit_text);
        emailEditText = view.findViewById(R.id.email_edit_text);
        phoneEditText = view.findViewById(R.id.phone_edit_text);
        saveButton = view.findViewById(R.id.save_changes_button);
        profileNameText = view.findViewById(R.id.profile_name);
        profileEmailText = view.findViewById(R.id.profile_email_display);

        SharedPreferences prefs = requireActivity().getSharedPreferences("prefs", Context.MODE_PRIVATE);
        userId = prefs.getInt("user_id", 0);

        loadLocalProfileData(prefs);
        if (userId > 0) {
            fetchProfileFromServer(userId, prefs);
        }

        saveButton.setOnClickListener(v -> saveProfileChanges(prefs));

        View.OnClickListener openPicker = v -> {
            try {
                pickImageLauncher.launch("image/*");
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Unable to open image picker: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        };
        editProfileImageButton.setOnClickListener(openPicker);
        profileImage.setOnClickListener(openPicker);

        return view;
    }

    private void loadLocalProfileData(SharedPreferences prefs) {
        String name = prefs.getString("full_name", "");
        String email = prefs.getString("email", "");
        String phone = prefs.getString("phone_" + userId, prefs.getString("phone", ""));

        applyProfileToUi(name, email, phone);
        loadSavedProfilePhoto();
    }

    private void applyProfileToUi(String name, String email, String phone) {
        String safeName = name != null ? name.trim() : "";
        String safeEmail = email != null ? email.trim() : "";
        String safePhone = phone != null ? phone.trim() : "";

        profileNameText.setText(safeName.isEmpty() ? "Officer" : safeName);
        profileEmailText.setText(safeEmail);
        nameEditText.setText(safeName);
        emailEditText.setText(safeEmail);
        phoneEditText.setText(safePhone);

        updateInitials(safeName);
    }

    private void updateInitials(String name) {
        if (tvInitials == null) return;
        if (profileImage.getDrawable() != null) {
            tvInitials.setVisibility(View.GONE);
            return;
        }
        String initials = "CS";
        if (name != null && !name.trim().isEmpty()) {
            String[] parts = name.trim().split("\\s+");
            if (parts.length >= 2) {
                initials = ("" + parts[0].charAt(0) + parts[1].charAt(0)).toUpperCase(Locale.ROOT);
            } else {
                initials = ("" + parts[0].charAt(0)).toUpperCase(Locale.ROOT);
            }
        }
        tvInitials.setText(initials);
        tvInitials.setVisibility(View.VISIBLE);
    }

    private void loadSavedProfilePhoto() {
        File photoFile = new File(requireContext().getFilesDir(), "profile_photo_" + userId + ".jpg");
        if (photoFile.exists() && photoFile.length() > 0) {
            Bitmap bmp = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
            if (bmp != null) {
                profileImage.setImageBitmap(bmp);
                tvInitials.setVisibility(View.GONE);
                return;
            }
        }
        profileImage.setImageDrawable(null);
        tvInitials.setVisibility(View.VISIBLE);
    }

    private void saveAndDisplayProfilePhoto(Uri uri) {
        File photoFile = new File(requireContext().getFilesDir(), "profile_photo_" + userId + ".jpg");
        try (InputStream is = requireContext().getContentResolver().openInputStream(uri);
             FileOutputStream fos = new FileOutputStream(photoFile)) {
            if (is == null) return;
            byte[] buf = new byte[4096];
            int read;
            while ((read = is.read(buf)) != -1) {
                fos.write(buf, 0, read);
            }
            fos.flush();
            Bitmap bmp = BitmapFactory.decodeFile(photoFile.getAbsolutePath());
            if (bmp != null) {
                profileImage.setImageBitmap(bmp);
                tvInitials.setVisibility(View.GONE);
                Toast.makeText(requireContext(), "Profile photo updated", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e(TAG, "Failed to save profile photo", e);
            Toast.makeText(requireContext(), "Failed to update photo: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private void fetchProfileFromServer(int targetUserId, SharedPreferences prefs) {
        progressBar.setVisibility(View.VISIBLE);
        new Thread(() -> {
            HttpURLConnection conn = null;
            try {
                URL url = new URL(ApiClient.BASE_URL + "get_profile.php");
                conn = (HttpURLConnection) url.openConnection();
                conn.setRequestMethod("POST");
                conn.setRequestProperty("Content-Type", "application/json; utf-8");
                conn.setDoOutput(true);
                conn.setConnectTimeout(6000);
                conn.setReadTimeout(6000);

                JSONObject payload = new JSONObject();
                payload.put("user_id", targetUserId);
                try (OutputStream os = conn.getOutputStream()) {
                    os.write(payload.toString().getBytes(StandardCharsets.UTF_8));
                }

                int code = conn.getResponseCode();
                if (code >= 200 && code < 400) {
                    try (InputStream in = new BufferedInputStream(conn.getInputStream());
                         BufferedReader reader = new BufferedReader(new InputStreamReader(in))) {
                        StringBuilder sb = new StringBuilder();
                        String line;
                        while ((line = reader.readLine()) != null) sb.append(line);
                        JSONObject resp = new JSONObject(sb.toString());
                        if (resp.optBoolean("success")) {
                            JSONObject profile = resp.optJSONObject("profile");
                            if (profile != null && isAdded() && getActivity() != null) {
                                String serverName = profile.optString("full_name", "");
                                String serverEmail = profile.optString("email", "");
                                String savedPhone = prefs.getString("phone_" + targetUserId, prefs.getString("phone", ""));
                                getActivity().runOnUiThread(() -> {
                                    if (!isAdded()) return;
                                    progressBar.setVisibility(View.GONE);
                                    prefs.edit()
                                            .putString("full_name", serverName)
                                            .putString("email", serverEmail)
                                            .apply();
                                    applyProfileToUi(serverName, serverEmail, savedPhone);
                                });
                                return;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                Log.d(TAG, "Profile fetch fallback to local prefs: " + e.getMessage());
            } finally {
                if (conn != null) conn.disconnect();
            }
            if (isAdded() && getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    if (isAdded()) progressBar.setVisibility(View.GONE);
                });
            }
        }).start();
    }

    private void saveProfileChanges(SharedPreferences prefs) {
        String name = nameEditText.getText().toString().trim();
        String email = emailEditText.getText().toString().trim();
        String phone = phoneEditText.getText().toString().trim();

        if (name.isEmpty()) {
            nameEditText.setError("Full Name is required");
            Toast.makeText(requireContext(), "Full Name is required", Toast.LENGTH_SHORT).show();
            return;
        }
        if (email.isEmpty()) {
            email = prefs.getString("email", "");
        }

        // Persist locally immediately
        prefs.edit()
                .putString("full_name", name)
                .putString("email", email)
                .putString("phone_" + userId, phone)
                .putString("phone", phone)
                .apply();
        applyProfileToUi(name, email, phone);

        if (userId <= 0 || email.isEmpty()) {
            Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        saveButton.setEnabled(false);

        Map<String, String> body = new HashMap<>();
        body.put("user_id", String.valueOf(userId));
        body.put("full_name", name);
        body.put("email", email);

        ApiService service = ApiClient.getClient().create(ApiService.class);
        service.updateProfile(body).enqueue(new Callback<ApiResponse>() {
            @Override
            public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                saveButton.setEnabled(true);
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {
                    Toast.makeText(requireContext(), "Profile updated successfully", Toast.LENGTH_SHORT).show();
                } else {
                    String msg = (response.body() != null && response.body().getMessage() != null)
                            ? response.body().getMessage()
                            : "Saved locally (server update failed)";
                    Toast.makeText(requireContext(), msg, Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<ApiResponse> call, Throwable t) {
                if (!isAdded()) return;
                progressBar.setVisibility(View.GONE);
                saveButton.setEnabled(true);
                Toast.makeText(requireContext(), "Profile updated locally", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
