package com.example.cybershieldapp;

import android.content.ContentResolver;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import okhttp3.MediaType;
import okhttp3.MultipartBody;
import okhttp3.RequestBody;
import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class DeepfakeDetectorFragment extends Fragment {

    DeepfakeClassifier classifier;
    View uploadArea;
    MaterialCardView previewCard;
    TextView txtFileName;
    MaterialButton btnChangeImage;
    MaterialButton btnRemoveImage;
    ImageView pickedImage;
    MaterialButton analyzeButton;
    LinearLayout analyzingLayout;
    ProgressBar progressBar;

    MaterialCardView resultCard;
    FrameLayout resultIconBg;
    ImageView resultIcon;
    TextView resultText;
    TextView txtResultSubtitle;
    TextView txtConfidenceBadge;
    LinearLayout confidenceSection;
    TextView txtConfidenceValue;
    LinearProgressIndicator confidenceProgress;
    MaterialButton btnSaveEvidence;

    Bitmap selectedBitmap;
    Uri selectedImageUri;
    String lastPredictionText;
    ExecutorService executor;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    handleSelectedImage(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_deepfake_detector, container, false);
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executor != null && !executor.isShutdown()) {
            executor.shutdownNow();
        }
    }

    private String getFileNameFromUri(Uri uri) {
        if (uri == null) return null;
        String result = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = requireContext().getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) result = cursor.getString(index);
                }
            } catch (Exception ignored) {}
        }
        if (result == null) result = uri.getLastPathSegment();
        return result;
    }

    private byte[] readBytesFromUri(Uri uri) throws IOException {
        ContentResolver cr = requireContext().getContentResolver();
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

    private void uploadEvidenceToServer(Uri uri, String prediction) {
        if (uri == null) {
            Toast.makeText(requireContext(), "No file to upload", Toast.LENGTH_SHORT).show();
            return;
        }

        // Use logged-in user_id from "prefs" (int), fallback to "cybershield_prefs" or "1"
        String resolvedUserId = "1";
        try {
            SharedPreferences mainPrefs = requireContext().getSharedPreferences("prefs", Context.MODE_PRIVATE);
            int intUserId = mainPrefs.getInt("user_id", -1);
            if (intUserId > 0) {
                resolvedUserId = String.valueOf(intUserId);
            } else {
                SharedPreferences legacyPrefs = requireContext().getSharedPreferences("cybershield_prefs", Context.MODE_PRIVATE);
                String prefUser = legacyPrefs.getString("user_id", "");
                if (prefUser != null && !prefUser.isEmpty()) resolvedUserId = prefUser;
            }
        } catch (Exception ignored) {}
        final String[] userIdHolder = new String[]{resolvedUserId};

        final String caseId = "1"; // default case; adapt if you want to let user choose
        final String evidenceName = getFileNameFromUri(uri) != null ? getFileNameFromUri(uri) : "image";
        final String evidenceType = "Image";
        final String description = "Deepfake Prediction: " + prediction;

        new Thread(() -> {
            try {
                byte[] fileBytes = readBytesFromUri(uri);
                String mime = requireContext().getContentResolver().getType(uri);
                if (mime == null) mime = "application/octet-stream";

                RequestBody userIdRb = RequestBody.create(MediaType.parse("text/plain"), userIdHolder[0]);
                RequestBody caseIdRb = RequestBody.create(MediaType.parse("text/plain"), caseId);
                RequestBody nameRb = RequestBody.create(MediaType.parse("text/plain"), evidenceName);
                RequestBody typeRb = RequestBody.create(MediaType.parse("text/plain"), evidenceType);
                RequestBody descRb = RequestBody.create(MediaType.parse("text/plain"), description);

                RequestBody fileRb = RequestBody.create(MediaType.parse(mime), fileBytes);
                MultipartBody.Part filePart = MultipartBody.Part.createFormData("file", evidenceName, fileRb);

                ApiService service = ApiClient.getClient().create(ApiService.class);
                Call<com.example.cybershieldapp.models.ApiResponse> call = service.uploadEvidence(userIdRb, caseIdRb, nameRb, typeRb, descRb, filePart);
                call.enqueue(new Callback<com.example.cybershieldapp.models.ApiResponse>() {
                    @Override
                    public void onResponse(Call<com.example.cybershieldapp.models.ApiResponse> call, Response<com.example.cybershieldapp.models.ApiResponse> response) {
                        if (response.isSuccessful() && response.body() != null) {
                            requireActivity().runOnUiThread(() -> {
                                Toast.makeText(requireContext(), "Upload saved: " + response.body().getMessage(), Toast.LENGTH_LONG).show();
                            });
                        } else {
                            requireActivity().runOnUiThread(() -> {
                                Toast.makeText(requireContext(), "Upload failed", Toast.LENGTH_LONG).show();
                            });
                        }
                    }

                    @Override
                    public void onFailure(Call<com.example.cybershieldapp.models.ApiResponse> call, Throwable t) {
                        requireActivity().runOnUiThread(() -> {
                            Toast.makeText(requireContext(), "Upload error: " + t.getMessage(), Toast.LENGTH_LONG).show();
                        });
                    }
                });

            } catch (IOException e) {
                requireActivity().runOnUiThread(() -> Toast.makeText(requireContext(), "Failed to read file: " + e.getMessage(), Toast.LENGTH_LONG).show());
            }
        }).start();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        uploadArea = view.findViewById(R.id.upload_area);
        previewCard = view.findViewById(R.id.preview_card);
        txtFileName = view.findViewById(R.id.txtFileName);
        btnChangeImage = view.findViewById(R.id.btnChangeImage);
        btnRemoveImage = view.findViewById(R.id.btnRemoveImage);
        pickedImage = view.findViewById(R.id.imagePreview);
        analyzeButton = view.findViewById(R.id.btnAnalyze);
        analyzingLayout = view.findViewById(R.id.analyzing_layout);
        progressBar = view.findViewById(R.id.progressBar);

        resultCard = view.findViewById(R.id.result_card);
        resultIconBg = view.findViewById(R.id.result_icon_bg);
        resultIcon = view.findViewById(R.id.result_icon);
        resultText = view.findViewById(R.id.txtResult);
        txtResultSubtitle = view.findViewById(R.id.txtResultSubtitle);
        txtConfidenceBadge = view.findViewById(R.id.txtConfidenceBadge);
        confidenceSection = view.findViewById(R.id.confidence_section);
        txtConfidenceValue = view.findViewById(R.id.txtConfidenceValue);
        confidenceProgress = view.findViewById(R.id.confidence_progress);
        btnSaveEvidence = view.findViewById(R.id.btnSaveEvidence);

        executor = Executors.newSingleThreadExecutor();
        analyzeButton.setEnabled(false);

        try {
            classifier = new DeepfakeClassifier(requireContext());
        } catch (Throwable t) {
            classifier = null;
            String msg = "Model load error: " + (t.getMessage() != null ? t.getMessage() : t.getClass().getSimpleName());
            showErrorCard(msg);
            Log.e("DeepfakeFrag", "Error loading model", t);
        }

        uploadArea.setOnClickListener(v -> launchImagePicker());
        pickedImage.setOnClickListener(v -> launchImagePicker());
        btnChangeImage.setOnClickListener(v -> launchImagePicker());
        btnRemoveImage.setOnClickListener(v -> clearSelectedImage());

        analyzeButton.setOnClickListener(v -> {
            if (classifier == null) {
                showErrorCard("Model not loaded");
                return;
            }
            if (selectedBitmap != null) {
                runClassification(selectedBitmap);
            } else {
                Toast.makeText(requireContext(), "Please select an image first", Toast.LENGTH_SHORT).show();
            }
        });

        btnSaveEvidence.setOnClickListener(v -> {
            if (selectedImageUri != null && lastPredictionText != null) {
                uploadEvidenceToServer(selectedImageUri, lastPredictionText);
            } else {
                Toast.makeText(requireContext(), "Analyze an image before saving", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void clearSelectedImage() {
        selectedBitmap = null;
        selectedImageUri = null;
        lastPredictionText = null;
        if (pickedImage != null) pickedImage.setImageDrawable(null);
        if (previewCard != null) previewCard.setVisibility(View.GONE);
        if (uploadArea != null) uploadArea.setVisibility(View.VISIBLE);
        if (resultCard != null) resultCard.setVisibility(View.GONE);
        if (analyzingLayout != null) analyzingLayout.setVisibility(View.GONE);
        if (analyzeButton != null) analyzeButton.setEnabled(false);
    }

    private void launchImagePicker() {
        try {
            pickImageLauncher.launch("image/*");
        } catch (Exception e) {
            if (isAdded()) {
                Toast.makeText(requireContext(), "Unable to open image picker: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void handleSelectedImage(Uri uri) {
        if (uri == null || !isAdded()) return;
        try {
            ContentResolver cr = requireContext().getContentResolver();
            BitmapFactory.Options opts = new BitmapFactory.Options();
            opts.inJustDecodeBounds = true;
            try (InputStream boundsStream = cr.openInputStream(uri)) {
                if (boundsStream == null) {
                    showErrorCard("Failed to open image");
                    return;
                }
                BitmapFactory.decodeStream(boundsStream, null, opts);
            }

            int maxDim = 1024;
            int inSampleSize = 1;
            while (opts.outWidth / inSampleSize > maxDim || opts.outHeight / inSampleSize > maxDim) {
                inSampleSize *= 2;
            }

            opts.inJustDecodeBounds = false;
            opts.inSampleSize = inSampleSize;
            Bitmap bitmap;
            try (InputStream decodeStream = cr.openInputStream(uri)) {
                if (decodeStream == null) {
                    showErrorCard("Failed to decode image");
                    return;
                }
                bitmap = BitmapFactory.decodeStream(decodeStream, null, opts);
            }

            if (bitmap == null) {
                showErrorCard("Unsupported or corrupted image");
                return;
            }

            selectedBitmap = bitmap;
            selectedImageUri = uri;
            lastPredictionText = null;

            String name = getFileNameFromUri(uri);
            if (txtFileName != null) {
                txtFileName.setText(name != null ? name : "Selected Image");
            }
            if (pickedImage != null) pickedImage.setImageBitmap(bitmap);
            if (uploadArea != null) uploadArea.setVisibility(View.GONE);
            if (previewCard != null) previewCard.setVisibility(View.VISIBLE);
            if (resultCard != null) resultCard.setVisibility(View.GONE);
            if (analyzeButton != null) analyzeButton.setEnabled(classifier != null);

            if (classifier != null) {
                runClassification(bitmap);
            } else {
                showErrorCard("Model not loaded");
            }
        } catch (Exception e) {
            Log.e("DeepfakeFrag", "Error loading selected image", e);
            showErrorCard("Failed to load image: " + e.getMessage());
        }
    }

    private void runClassification(Bitmap bmpForTask) {
        if (classifier == null || bmpForTask == null) return;
        if (resultCard != null) resultCard.setVisibility(View.GONE);
        if (analyzingLayout != null) analyzingLayout.setVisibility(View.VISIBLE);
        if (analyzeButton != null) analyzeButton.setEnabled(false);

        executor.submit(() -> {
            try {
                String res = classifier.classify(bmpForTask);
                Log.i("DeepfakeFrag", "Prediction: " + res);

                String display = res;
                int idx = res.indexOf(" scores=");
                if (idx == -1) idx = res.indexOf(" score=");
                if (idx != -1) display = res.substring(0, idx).trim();

                final String uiText = display;
                if (!isAdded() || getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    if (!isAdded()) return;
                    if (analyzingLayout != null) analyzingLayout.setVisibility(View.GONE);
                    if (analyzeButton != null) analyzeButton.setEnabled(true);
                    showPredictionCard(uiText);
                });
            } catch (Throwable t) {
                Log.e("DeepfakeFrag", "Classification error", t);
                if (!isAdded() || getActivity() == null) return;
                getActivity().runOnUiThread(() -> {
                    if (!isAdded()) return;
                    String err = t.getMessage() == null ? t.getClass().getSimpleName() : t.getMessage();
                    if (analyzingLayout != null) analyzingLayout.setVisibility(View.GONE);
                    if (analyzeButton != null) analyzeButton.setEnabled(true);
                    showErrorCard("Classification error: " + err);
                });
            }
        });
    }

    private void showPredictionCard(String rawDisplay) {
        lastPredictionText = rawDisplay;
        String upper = rawDisplay.toUpperCase(Locale.ROOT);

        Integer confidence = extractPercentage(rawDisplay);
        String label;
        String subtitle;
        int accentColor;
        int badgeBgColor;
        int iconRes;

        if (upper.contains("NOT HUMAN")) {
            label = "NOT HUMAN";
            subtitle = "No human face detected in the selected image.";
            accentColor = Color.parseColor("#EF6C00");
            badgeBgColor = Color.parseColor("#FFF3E0");
            iconRes = R.drawable.ic_shield;
        } else if (upper.contains("FAKE")) {
            label = "FAKE";
            subtitle = "Potential AI-generated or manipulated content detected.";
            accentColor = Color.parseColor("#D32F2F");
            badgeBgColor = Color.parseColor("#FFEBEE");
            iconRes = R.drawable.ic_warning;
        } else if (upper.contains("REAL")) {
            label = "REAL";
            subtitle = "No manipulation patterns detected in the image.";
            accentColor = Color.parseColor("#2E7D32");
            badgeBgColor = Color.parseColor("#E8F5E9");
            iconRes = R.drawable.ic_check;
        } else {
            label = rawDisplay;
            subtitle = "Forensic model evaluation complete.";
            accentColor = Color.parseColor("#303F9F");
            badgeBgColor = Color.parseColor("#E8EAF6");
            iconRes = R.drawable.ic_shield;
        }

        if (resultCard != null) {
            resultCard.setStrokeColor(accentColor);
            resultCard.setVisibility(View.VISIBLE);
        }
        if (resultText != null) {
            resultText.setText(label);
            resultText.setTextColor(accentColor);
        }
        if (txtResultSubtitle != null) {
            txtResultSubtitle.setText(subtitle);
        }
        if (resultIcon != null) {
            resultIcon.setImageResource(iconRes);
            resultIcon.setImageTintList(ColorStateList.valueOf(accentColor));
        }
        if (resultIconBg != null) {
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(badgeBgColor);
            resultIconBg.setBackground(circle);
        }

        if (confidence != null) {
            String pctText = confidence + "%";
            if (txtConfidenceBadge != null) {
                txtConfidenceBadge.setText(pctText);
                txtConfidenceBadge.setTextColor(accentColor);
                txtConfidenceBadge.setVisibility(View.VISIBLE);
            }
            if (confidenceSection != null) confidenceSection.setVisibility(View.VISIBLE);
            if (txtConfidenceValue != null) txtConfidenceValue.setText(pctText);
            if (confidenceProgress != null) {
                confidenceProgress.setIndicatorColor(accentColor);
                confidenceProgress.setProgress(confidence);
            }
        } else {
            if (txtConfidenceBadge != null) txtConfidenceBadge.setVisibility(View.GONE);
            if (confidenceSection != null) confidenceSection.setVisibility(View.GONE);
        }

        if (btnSaveEvidence != null) {
            btnSaveEvidence.setVisibility(selectedImageUri != null ? View.VISIBLE : View.GONE);
        }
    }

    private void showErrorCard(String message) {
        lastPredictionText = null;
        if (resultCard != null) {
            resultCard.setStrokeColor(Color.parseColor("#D32F2F"));
            resultCard.setVisibility(View.VISIBLE);
        }
        if (resultText != null) {
            resultText.setText("ERROR");
            resultText.setTextColor(Color.parseColor("#D32F2F"));
        }
        if (txtResultSubtitle != null) txtResultSubtitle.setText(message);
        if (resultIcon != null) {
            resultIcon.setImageResource(R.drawable.ic_warning);
            resultIcon.setImageTintList(ColorStateList.valueOf(Color.parseColor("#D32F2F")));
        }
        if (resultIconBg != null) {
            GradientDrawable circle = new GradientDrawable();
            circle.setShape(GradientDrawable.OVAL);
            circle.setColor(Color.parseColor("#FFEBEE"));
            resultIconBg.setBackground(circle);
        }
        if (txtConfidenceBadge != null) txtConfidenceBadge.setVisibility(View.GONE);
        if (confidenceSection != null) confidenceSection.setVisibility(View.GONE);
        if (btnSaveEvidence != null) btnSaveEvidence.setVisibility(View.GONE);
    }

    @Nullable
    private Integer extractPercentage(String text) {
        Matcher m = Pattern.compile("(\\d{1,3})\\s*%").matcher(text);
        if (m.find()) {
            try {
                int val = Integer.parseInt(m.group(1));
                return Math.max(0, Math.min(100, val));
            } catch (NumberFormatException ignored) {}
        }
        return null;
    }
}
