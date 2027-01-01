package com.example.cybershieldapp;

import android.app.Activity;
import android.content.ContentResolver;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.example.cybershieldapp.models.ApiResponse;
import com.example.cybershieldapp.models.CaseModel;
import com.example.cybershieldapp.models.GetCasesResponse;
import com.google.android.material.textfield.TextInputEditText;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.HashMap;
import java.util.Map;
import com.google.gson.Gson;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class UploadEvidenceActivity extends AppCompatActivity {

    private static final int PICK_FILE_REQUEST = 1001;

    private Spinner caseSpinner;
    private Spinner evidenceTypeSpinner;
    private Button chooseFileButton;
    private TextView fileNameText;
    private Button uploadButton;
    private TextInputEditText descriptionInput;
    private TextView dateTimeText;

    private Uri selectedFileUri;
    private String selectedFileName;

    private final List<Integer> caseIds = new ArrayList<>();
    private ArrayAdapter<String> caseAdapter;
    private List<String> caseList = new ArrayList<>();
    private String userId = "1";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_upload_evidence);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        caseSpinner = findViewById(R.id.case_spinner);
        evidenceTypeSpinner = findViewById(R.id.evidence_type_spinner);
        chooseFileButton = findViewById(R.id.choose_file_button);
        fileNameText = findViewById(R.id.file_name_text);
        uploadButton = findViewById(R.id.upload_evidence_button);
        dateTimeText = findViewById(R.id.date_time_text);
        descriptionInput = findViewById(R.id.description_input);

        ArrayList<String> placeholder = new ArrayList<>();
        placeholder.add("Choose a case");
        caseAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, placeholder);
        caseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        caseSpinner.setAdapter(caseAdapter);

        ArrayAdapter<String> evidenceAdapter = new ArrayAdapter<>(this,
            android.R.layout.simple_spinner_item, new String[]{"Image"});
        evidenceAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        evidenceTypeSpinner.setAdapter(evidenceAdapter);

        SimpleDateFormat sdf = new SimpleDateFormat("dd/MM/yyyy hh:mm a", Locale.getDefault());
        dateTimeText.setText(sdf.format(new Date()));

        String intentUser = getIntent().getStringExtra("user_id");
        if (intentUser != null && !intentUser.isEmpty()) {
            userId = intentUser;
        } else {
            try {
                SharedPreferences prefs = getSharedPreferences("cybershield_prefs", MODE_PRIVATE);
                String prefUser = prefs.getString("user_id", "");
                if (prefUser != null && !prefUser.isEmpty()) userId = prefUser;
            } catch (Exception ignored) {
            }
        }

        fetchCases();

        chooseFileButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
                intent.setType("image/*");
                startActivityForResult(Intent.createChooser(intent, "Choose file"), PICK_FILE_REQUEST);
            }
        });

        uploadButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                uploadEvidence();
            }
        });
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == PICK_FILE_REQUEST && resultCode == Activity.RESULT_OK && data != null) {
            selectedFileUri = data.getData();
            selectedFileName = getFileName(selectedFileUri);
            fileNameText.setText(selectedFileName != null ? selectedFileName : "selected file");
        }
    }

    private String getFileName(Uri uri) {
        if (uri == null) return null;
        String result = null;
        if ("content".equals(uri.getScheme())) {
            Cursor cursor = null;
            try {
                cursor = getContentResolver().query(uri, null, null, null, null);
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) result = cursor.getString(index);
                }
            } finally {
                if (cursor != null) cursor.close();
            }
        }
        if (result == null) {
            result = uri.getLastPathSegment();
        }
        return result;
    }

    private void fetchCases() {

        caseList.clear();
        caseList.add("Choose a case");

        caseAdapter = new ArrayAdapter<>(
                this,
                android.R.layout.simple_spinner_item,
                caseList
        );
        caseAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        caseSpinner.setAdapter(caseAdapter);

        Map<String, String> body = new HashMap<>();
        body.put("user_id", "1"); // HARD CODE FOR TESTING

        ApiService apiService = ApiClient.getClient().create(ApiService.class);

        apiService.getCases(body).enqueue(new Callback<GetCasesResponse>() {
            @Override
            public void onResponse(Call<GetCasesResponse> call, Response<GetCasesResponse> response) {

                Log.d("FetchCasesRaw", new Gson().toJson(response.body()));

                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()) {

                    for (CaseModel c : response.body().getCases()) {
                        caseList.add(c.getCase_title());
                        caseIds.add(c.getId());
                    }

                    caseAdapter.notifyDataSetChanged();
                }
            }

            @Override
            public void onFailure(Call<GetCasesResponse> call, Throwable t) {
                Log.e("FetchCasesError", t.getMessage());
            }
        });
    }

    private void uploadEvidence() {
        if (selectedFileUri == null) {
            Toast.makeText(this, "Please choose a file", Toast.LENGTH_SHORT).show();
            return;
        }
        int pos = caseSpinner.getSelectedItemPosition();
        if (pos <= 0 || pos >= caseIds.size()) {
            Toast.makeText(this, "Please choose a case", Toast.LENGTH_SHORT).show();
            return;
        }
        String caseId = String.valueOf(caseIds.get(pos));
        String evidenceName = selectedFileName != null ? selectedFileName : "file";
        String evidenceType = evidenceTypeSpinner.getSelectedItem().toString();
        String description = "";
        if (descriptionInput != null && descriptionInput.getText() != null) {
            description = descriptionInput.getText().toString();
        }

        try {
            byte[] fileBytes = readBytesFromUri(selectedFileUri);
            String mime = getContentResolver().getType(selectedFileUri);
            if (mime == null) mime = "application/octet-stream";

            RequestBody userIdRb = RequestBody.create(MediaType.parse("text/plain"), userId);
            RequestBody caseIdRb = RequestBody.create(MediaType.parse("text/plain"), caseId);
            RequestBody nameRb = RequestBody.create(MediaType.parse("text/plain"), evidenceName);
            RequestBody typeRb = RequestBody.create(MediaType.parse("text/plain"), evidenceType);
            RequestBody descRb = RequestBody.create(MediaType.parse("text/plain"), description);

            RequestBody fileRb = RequestBody.create(MediaType.parse(mime), fileBytes);
            MultipartBody.Part filePart = MultipartBody.Part.createFormData("file", selectedFileName, fileRb);

            ApiService service = ApiClient.getClient().create(ApiService.class);
            Call<ApiResponse> call = service.uploadEvidence(userIdRb, caseIdRb, nameRb, typeRb, descRb, filePart);
            call.enqueue(new Callback<ApiResponse>() {
                @Override
                public void onResponse(Call<ApiResponse> call, Response<ApiResponse> response) {
                    if (response.isSuccessful() && response.body() != null) {
                        Toast.makeText(UploadEvidenceActivity.this, response.body().getMessage(), Toast.LENGTH_SHORT).show();
                        finish();
                    } else {
                        Toast.makeText(UploadEvidenceActivity.this, "Upload failed", Toast.LENGTH_SHORT).show();
                        Log.e("Upload", "Response code: " + response.code());
                    }
                }

                @Override
                public void onFailure(Call<ApiResponse> call, Throwable t) {
                    Toast.makeText(UploadEvidenceActivity.this, "Upload error: " + t.getMessage(), Toast.LENGTH_SHORT).show();
                    Log.e("Upload", "onFailure", t);
                }
            });

        } catch (IOException e) {
            Toast.makeText(this, "Failed to read file: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }

    private byte[] readBytesFromUri(Uri uri) throws IOException {
        ContentResolver cr = getContentResolver();
        try (InputStream inputStream = cr.openInputStream(uri);
             ByteArrayOutputStream buffer = new ByteArrayOutputStream()) {
            if (inputStream == null) throw new IOException("Unable to open input stream");
            int nRead;
            byte[] data = new byte[4096];
            while ((nRead = inputStream.read(data, 0, data.length)) != -1) {
                buffer.write(data, 0, nRead);
            }
            buffer.flush();
            return buffer.toByteArray();
        }
    }
}
