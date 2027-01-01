package com.example.cybershieldapp;

import android.content.ContentValues;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.graphics.Typeface;
import android.graphics.pdf.PdfDocument;
import android.graphics.pdf.PdfRenderer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.os.ParcelFileDescriptor;
import android.provider.MediaStore;
import android.text.TextPaint;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.MenuItem;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.ActionBarDrawerToggle;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.GravityCompat;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.drawerlayout.widget.DrawerLayout;

import com.example.cybershieldapp.models.CaseModel;
import com.example.cybershieldapp.models.Evidence;
import com.example.cybershieldapp.models.Forensics;
import com.example.cybershieldapp.models.GenerateReportResponse;
import com.example.cybershieldapp.models.GetCasesResponse;
import com.example.cybershieldapp.network.ApiClient;
import com.example.cybershieldapp.network.ApiService;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.navigation.NavigationView;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;

public class ReportActivity extends AppCompatActivity implements NavigationView.OnNavigationItemSelectedListener {

    private static final String TAG = "ReportActivity";

    private DrawerLayout drawerLayout;
    private Spinner spinnerSelectCase;
    private TextView tvSelectPrompt;
    private MaterialCardView cardCaseSummary;
    private TextView tvSummaryTitle;
    private TextView tvSummaryStatus;
    private TextView tvSummaryDate;
    private TextView tvSummaryEvidenceCount;
    private LinearLayout llEvidenceFilterSection;
    private LinearLayout llEvidenceCheckboxes;
    private LinearLayout llReportLoading;
    private TextView tvLoadingLabel;
    private MaterialButton btnPreviewPdf;
    private MaterialButton btnDownloadPdf;

    private String userId = "1";
    private String effectiveCaseUserId = "1";
    private String officerName = "Assigned Officer";

    private final List<CaseModel> caseList = new ArrayList<>();
    private CaseModel selectedCase = null;
    private final List<Evidence> caseEvidence = new ArrayList<>();
    private final List<CheckBox> evidenceCheckBoxes = new ArrayList<>();
    private final List<Forensics> caseForensics = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_report);
        NavigationHelper.setupBackToHome(this);

        View appBarContainer = findViewById(R.id.app_bar_container);
        if (appBarContainer != null) {
            ViewCompat.setOnApplyWindowInsetsListener(appBarContainer, (v, insets) -> {
                Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
                v.setPadding(v.getPaddingLeft(), systemBars.top, v.getPaddingRight(), v.getPaddingBottom());
                return insets;
            });
        }

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        drawerLayout = findViewById(R.id.drawer_layout);
        NavigationView navigationView = findViewById(R.id.nav_view);
        if (navigationView != null) {
            navigationView.setNavigationItemSelectedListener(this);
        }
        if (drawerLayout != null && toolbar != null) {
            ActionBarDrawerToggle toggle = new ActionBarDrawerToggle(
                    this, drawerLayout, toolbar,
                    R.string.navigation_drawer_open,
                    R.string.navigation_drawer_close
            );
            toggle.getDrawerArrowDrawable().setColor(Color.WHITE);
            drawerLayout.addDrawerListener(toggle);
            toggle.syncState();
        }

        spinnerSelectCase = findViewById(R.id.spinner_select_case);
        tvSelectPrompt = findViewById(R.id.tv_select_prompt);
        cardCaseSummary = findViewById(R.id.card_case_summary);
        tvSummaryTitle = findViewById(R.id.tv_summary_title);
        tvSummaryStatus = findViewById(R.id.tv_summary_status);
        tvSummaryDate = findViewById(R.id.tv_summary_date);
        tvSummaryEvidenceCount = findViewById(R.id.tv_summary_evidence_count);
        llEvidenceFilterSection = findViewById(R.id.ll_evidence_filter_section);
        llEvidenceCheckboxes = findViewById(R.id.ll_evidence_checkboxes);
        llReportLoading = findViewById(R.id.ll_report_loading);
        tvLoadingLabel = findViewById(R.id.tv_loading_label);
        btnPreviewPdf = findViewById(R.id.btn_preview_pdf);
        btnDownloadPdf = findViewById(R.id.generate_pdf_button);

        resolveUserInfo();
        setActionButtonsEnabled(false);

        btnPreviewPdf.setOnClickListener(v -> {
            if (selectedCase == null) {
                Toast.makeText(this, "Please select a case first", Toast.LENGTH_SHORT).show();
                return;
            }
            generateAndPreviewPdf();
        });

        btnDownloadPdf.setOnClickListener(v -> {
            if (selectedCase == null) {
                Toast.makeText(this, "Please select a case first", Toast.LENGTH_SHORT).show();
                return;
            }
            generateAndDownloadPdf();
        });

        loadCasesList(userId, true);
    }

    private void resolveUserInfo() {
        String intentUser = getIntent().getStringExtra("user_id");
        if (intentUser != null && !intentUser.isEmpty()) {
            userId = intentUser;
        } else {
            SharedPreferences mainPrefs = getSharedPreferences("prefs", MODE_PRIVATE);
            int intId = mainPrefs.getInt("user_id", -1);
            if (intId > 0) {
                userId = String.valueOf(intId);
            } else {
                SharedPreferences legacyPrefs = getSharedPreferences("cybershield_prefs", MODE_PRIVATE);
                String prefUser = legacyPrefs.getString("user_id", "");
                if (prefUser != null && !prefUser.isEmpty()) {
                    userId = prefUser;
                }
            }
            String name = mainPrefs.getString("name", "");
            if (name == null || name.trim().isEmpty()) {
                name = mainPrefs.getString("email", "Officer #" + userId);
            }
            officerName = name;
        }
    }

    private void setActionButtonsEnabled(boolean enabled) {
        btnPreviewPdf.setEnabled(enabled);
        btnDownloadPdf.setEnabled(enabled);
        btnPreviewPdf.setAlpha(enabled ? 1.0f : 0.5f);
        btnDownloadPdf.setAlpha(enabled ? 1.0f : 0.5f);
    }

    private void showLoading(boolean show, String message) {
        llReportLoading.setVisibility(show ? View.VISIBLE : View.GONE);
        if (message != null) tvLoadingLabel.setText(message);
    }

    private void loadCasesList(String targetUserId, boolean allowFallbackToDefaultUser) {
        showLoading(true, "Loading cases...");
        Map<String, String> body = new HashMap<>();
        body.put("user_id", targetUserId);
        body.put("status", "all");

        ApiService api = ApiClient.getClient().create(ApiService.class);
        api.getCases(body).enqueue(new Callback<GetCasesResponse>() {
            @Override
            public void onResponse(Call<GetCasesResponse> call, Response<GetCasesResponse> response) {
                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()
                        && response.body().getCases() != null && !response.body().getCases().isEmpty()) {
                    showLoading(false, null);
                    effectiveCaseUserId = targetUserId;
                    populateCasesSpinner(response.body().getCases());
                } else if (allowFallbackToDefaultUser && !"1".equals(targetUserId)) {
                    // Fallback to default user_id=1 (same as CaseManagementActivity)
                    loadCasesList("1", false);
                } else {
                    showLoading(false, null);
                    effectiveCaseUserId = targetUserId;
                    populateCasesSpinner(new ArrayList<>());
                    Toast.makeText(ReportActivity.this, "No cases found", Toast.LENGTH_SHORT).show();
                }
            }

            @Override
            public void onFailure(Call<GetCasesResponse> call, Throwable t) {
                if (allowFallbackToDefaultUser && !"1".equals(targetUserId)) {
                    loadCasesList("1", false);
                } else {
                    showLoading(false, null);
                    populateCasesSpinner(new ArrayList<>());
                    Toast.makeText(ReportActivity.this, "Failed to load cases: " + t.getMessage(), Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    private void populateCasesSpinner(List<CaseModel> fetchedCases) {
        caseList.clear();
        List<String> labels = new ArrayList<>();
        labels.add("Select a case...");

        if (fetchedCases != null) {
            caseList.addAll(fetchedCases);
            for (CaseModel c : caseList) {
                labels.add("Case #" + c.getId() + " - " + (c.getCase_title() != null ? c.getCase_title() : "Untitled"));
            }
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                ReportActivity.this,
                android.R.layout.simple_spinner_item,
                labels
        );
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerSelectCase.setAdapter(adapter);

        spinnerSelectCase.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position <= 0 || position - 1 >= caseList.size()) {
                    selectedCase = null;
                    caseEvidence.clear();
                    caseForensics.clear();
                    cardCaseSummary.setVisibility(View.GONE);
                    tvSelectPrompt.setVisibility(View.VISIBLE);
                    setActionButtonsEnabled(false);
                    return;
                }
                CaseModel picked = caseList.get(position - 1);
                tvSelectPrompt.setVisibility(View.GONE);
                fetchSingleCaseReportData(picked);
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void fetchSingleCaseReportData(CaseModel pickedCase) {
        showLoading(true, "Loading case details & evidence...");
        setActionButtonsEnabled(false);

        Map<String, String> body = new HashMap<>();
        body.put("user_id", effectiveCaseUserId);
        body.put("case_id", String.valueOf(pickedCase.getId()));

        ApiService api = ApiClient.getClient().create(ApiService.class);
        api.generateReport(body).enqueue(new Callback<GenerateReportResponse>() {
            @Override
            public void onResponse(Call<GenerateReportResponse> call, Response<GenerateReportResponse> response) {
                showLoading(false, null);
                caseEvidence.clear();
                caseForensics.clear();

                if (response.isSuccessful() && response.body() != null && response.body().isSuccess()
                        && response.body().getReport() != null) {
                    GenerateReportResponse.Report rep = response.body().getReport();
                    selectedCase = rep.getSingleCase() != null ? rep.getSingleCase() : pickedCase;
                    if (rep.getEvidence() != null) {
                        caseEvidence.addAll(rep.getEvidence());
                    }
                    if (rep.getForensics() != null) {
                        caseForensics.addAll(rep.getForensics());
                    }
                } else {
                    selectedCase = pickedCase;
                }

                renderCaseSummary();
                setActionButtonsEnabled(true);
            }

            @Override
            public void onFailure(Call<GenerateReportResponse> call, Throwable t) {
                showLoading(false, null);
                selectedCase = pickedCase;
                caseEvidence.clear();
                caseForensics.clear();
                renderCaseSummary();
                setActionButtonsEnabled(true);
                Toast.makeText(ReportActivity.this, "Loaded basic case info (network error: " + t.getMessage() + ")", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void renderCaseSummary() {
        if (selectedCase == null) return;
        cardCaseSummary.setVisibility(View.VISIBLE);

        String title = selectedCase.getCase_title() != null ? selectedCase.getCase_title() : "Case #" + selectedCase.getId();
        String status = selectedCase.getStatus() != null && !selectedCase.getStatus().isEmpty() ? selectedCase.getStatus() : "Open";
        String date = selectedCase.getCreated_at() != null && !selectedCase.getCreated_at().isEmpty() ? selectedCase.getCreated_at() : "N/A";

        tvSummaryTitle.setText("Case #" + selectedCase.getId() + ": " + title);
        tvSummaryStatus.setText(status);
        tvSummaryDate.setText("Date: " + date);
        tvSummaryEvidenceCount.setText("Attached Evidence Items: " + caseEvidence.size());

        llEvidenceCheckboxes.removeAllViews();
        evidenceCheckBoxes.clear();

        if (caseEvidence.isEmpty()) {
            llEvidenceFilterSection.setVisibility(View.GONE);
        } else {
            llEvidenceFilterSection.setVisibility(View.VISIBLE);
            for (Evidence ev : caseEvidence) {
                CheckBox cb = new CheckBox(this);
                String label = "#" + ev.getId() + " - " + (ev.getEvidence_name() != null ? ev.getEvidence_name() : "Evidence")
                        + (ev.getEvidence_type() != null && !ev.getEvidence_type().isEmpty() ? " (" + ev.getEvidence_type() + ")" : "");
                cb.setText(label);
                cb.setChecked(true);
                cb.setTextSize(13f);
                cb.setTextColor(Color.parseColor("#333333"));
                llEvidenceCheckboxes.addView(cb);
                evidenceCheckBoxes.add(cb);
            }
        }
    }

    private List<Evidence> getSelectedEvidence() {
        List<Evidence> selected = new ArrayList<>();
        for (int i = 0; i < caseEvidence.size() && i < evidenceCheckBoxes.size(); i++) {
            if (evidenceCheckBoxes.get(i).isChecked()) {
                selected.add(caseEvidence.get(i));
            }
        }
        return selected;
    }

    private String getReportFileName() {
        int id = selectedCase != null ? selectedCase.getId() : 0;
        return "Case_" + id + "_Report.pdf";
    }

    private void generateAndPreviewPdf() {
        final CaseModel targetCase = selectedCase;
        final List<Evidence> selectedEvidence = getSelectedEvidence();
        final List<Forensics> forensicsCopy = new ArrayList<>(caseForensics);

        showLoading(true, "Generating PDF preview...");
        setActionButtonsEnabled(false);

        new Thread(() -> {
            PdfDocument doc = null;
            try {
                doc = buildCasePdfDocument(targetCase, selectedEvidence, forensicsCopy);
                File previewFile = new File(getCacheDir(), getReportFileName());
                try (FileOutputStream fos = new FileOutputStream(previewFile)) {
                    doc.writeTo(fos);
                }
                doc.close();
                doc = null;

                runOnUiThread(() -> {
                    showLoading(false, null);
                    setActionButtonsEnabled(true);
                    showPdfPreviewDialog(previewFile);
                });
            } catch (Exception e) {
                Log.e(TAG, "Preview generation failed", e);
                if (doc != null) doc.close();
                runOnUiThread(() -> {
                    showLoading(false, null);
                    setActionButtonsEnabled(true);
                    Toast.makeText(ReportActivity.this, "Preview failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private void showPdfPreviewDialog(File pdfFile) {
        try {
            ParcelFileDescriptor pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY);
            PdfRenderer renderer = new PdfRenderer(pfd);
            int pageCount = renderer.getPageCount();
            if (pageCount == 0) {
                renderer.close();
                pfd.close();
                Toast.makeText(this, "Generated PDF has no pages", Toast.LENGTH_SHORT).show();
                return;
            }

            View view = LayoutInflater.from(this).inflate(R.layout.dialog_pdf_preview, null);
            ImageView ivPage = view.findViewById(R.id.iv_pdf_page);
            Button btnPrev = view.findViewById(R.id.btn_prev_page);
            Button btnNext = view.findViewById(R.id.btn_next_page);
            TextView tvIndicator = view.findViewById(R.id.tv_page_indicator);

            final int[] currentPageIdx = {0};
            final Bitmap[] currentBitmap = {null};

            Runnable renderCurrentPage = () -> {
                PdfRenderer.Page page = renderer.openPage(currentPageIdx[0]);
                Bitmap bmp = Bitmap.createBitmap(page.getWidth() * 2, page.getHeight() * 2, Bitmap.Config.ARGB_8888);
                bmp.eraseColor(Color.WHITE);
                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY);
                page.close();

                if (currentBitmap[0] != null && !currentBitmap[0].isRecycled()) {
                    currentBitmap[0].recycle();
                }
                currentBitmap[0] = bmp;
                ivPage.setImageBitmap(bmp);
                tvIndicator.setText("Page " + (currentPageIdx[0] + 1) + " / " + pageCount);
                btnPrev.setEnabled(currentPageIdx[0] > 0);
                btnNext.setEnabled(currentPageIdx[0] < pageCount - 1);
            };

            btnPrev.setOnClickListener(v -> {
                if (currentPageIdx[0] > 0) {
                    currentPageIdx[0]--;
                    renderCurrentPage.run();
                }
            });
            btnNext.setOnClickListener(v -> {
                if (currentPageIdx[0] < pageCount - 1) {
                    currentPageIdx[0]++;
                    renderCurrentPage.run();
                }
            });

            renderCurrentPage.run();

            AlertDialog dlg = new AlertDialog.Builder(this)
                    .setTitle(getReportFileName())
                    .setView(view)
                    .setNegativeButton("Close", null)
                    .setPositiveButton("Download / Share", (d, w) -> generateAndDownloadPdf())
                    .create();

            dlg.setOnDismissListener(d -> {
                try {
                    if (currentBitmap[0] != null && !currentBitmap[0].isRecycled()) {
                        currentBitmap[0].recycle();
                    }
                    renderer.close();
                    pfd.close();
                } catch (Exception ignored) {}
            });
            dlg.show();
        } catch (Exception e) {
            Log.e(TAG, "Unable to open PDF preview", e);
            Toast.makeText(this, "Unable to preview PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private void generateAndDownloadPdf() {
        final CaseModel targetCase = selectedCase;
        final List<Evidence> selectedEvidence = getSelectedEvidence();
        final List<Forensics> forensicsCopy = new ArrayList<>(caseForensics);
        final String filename = getReportFileName();

        showLoading(true, "Saving " + filename + "...");
        setActionButtonsEnabled(false);

        new Thread(() -> {
            PdfDocument document = null;
            try {
                document = buildCasePdfDocument(targetCase, selectedEvidence, forensicsCopy);
                Uri savedUri = savePdfToDownloads(document, filename);
                document.close();
                document = null;

                runOnUiThread(() -> {
                    showLoading(false, null);
                    setActionButtonsEnabled(true);
                    Toast.makeText(ReportActivity.this, "Saved to Downloads: " + filename, Toast.LENGTH_LONG).show();
                    if (savedUri != null) {
                        shareOrOpenPdf(savedUri, filename);
                    }
                });
            } catch (Exception e) {
                Log.e(TAG, "PDF download failed", e);
                if (document != null) document.close();
                runOnUiThread(() -> {
                    showLoading(false, null);
                    setActionButtonsEnabled(true);
                    Toast.makeText(ReportActivity.this, "Failed to save PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }
        }).start();
    }

    private Uri savePdfToDownloads(PdfDocument document, String filename) throws IOException {
        ContentValues values = new ContentValues();
        values.put(MediaStore.Downloads.DISPLAY_NAME, filename);
        values.put(MediaStore.Downloads.MIME_TYPE, "application/pdf");
        values.put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/CyberShield");
        Uri outUri = getContentResolver().insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values);
        if (outUri != null) {
            try (OutputStream out = getContentResolver().openOutputStream(outUri)) {
                if (out == null) throw new IOException("Unable to open output stream");
                document.writeTo(out);
            }
            return outUri;
        }
        File fallback = new File(getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), filename);
        try (OutputStream out = new FileOutputStream(fallback)) {
            document.writeTo(out);
        }
        return null;
    }

    private void shareOrOpenPdf(Uri uri, String filename) {
        Intent shareIntent = new Intent(Intent.ACTION_SEND);
        shareIntent.setType("application/pdf");
        shareIntent.putExtra(Intent.EXTRA_STREAM, uri);
        shareIntent.putExtra(Intent.EXTRA_SUBJECT, filename);
        shareIntent.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION);
        startActivity(Intent.createChooser(shareIntent, "Share or Open " + filename));
    }

    private PdfDocument buildCasePdfDocument(CaseModel caseModel, List<Evidence> evidenceList, List<Forensics> forensicsList) {
        PdfDocument document = new PdfDocument();
        final int pageWidth = 595;
        final int pageHeight = 842;
        final int margin = 28;
        final int contentWidth = pageWidth - margin * 2;

        Paint headerBgPaint = new Paint();
        headerBgPaint.setColor(0xFF303F9F);

        Paint headerTitlePaint = new Paint();
        headerTitlePaint.setColor(Color.WHITE);
        headerTitlePaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        headerTitlePaint.setTextSize(15);

        Paint headerSubPaint = new Paint();
        headerSubPaint.setColor(0xFFE8EAF6);
        headerSubPaint.setTextSize(10);

        Paint sectionPaint = new Paint();
        sectionPaint.setColor(0xFF303F9F);
        sectionPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        sectionPaint.setTextSize(13);

        Paint labelPaint = new Paint();
        labelPaint.setColor(0xFF212121);
        labelPaint.setTypeface(Typeface.create(Typeface.DEFAULT, Typeface.BOLD));
        labelPaint.setTextSize(11);

        TextPaint bodyPaint = new TextPaint();
        bodyPaint.setColor(0xFF424242);
        bodyPaint.setTextSize(11);

        Paint dividerPaint = new Paint();
        dividerPaint.setColor(0xFFE0E0E0);
        dividerPaint.setStrokeWidth(1f);

        int pageNum = 1;
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create();
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();

        // Top Banner
        canvas.drawRect(0, 0, pageWidth, 68, headerBgPaint);
        canvas.drawText("Cyber Shield Investigation Platform - Case Report", margin, 30, headerTitlePaint);
        String generatedDate = new SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(new Date());
        canvas.drawText("Generated: " + generatedDate, margin, 50, headerSubPaint);

        int y = 92;

        // Case Details Section
        canvas.drawText("CASE DETAILS", margin, y, sectionPaint);
        y += 6;
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint);
        y += 18;

        String caseIdStr = caseModel != null ? String.valueOf(caseModel.getId()) : "N/A";
        String caseTitle = caseModel != null && caseModel.getCase_title() != null ? caseModel.getCase_title() : "N/A";
        String caseStatus = caseModel != null && caseModel.getStatus() != null && !caseModel.getStatus().isEmpty() ? caseModel.getStatus() : "Open";
        String caseDate = caseModel != null && caseModel.getCreated_at() != null && !caseModel.getCreated_at().isEmpty() ? caseModel.getCreated_at() : "N/A";
        String caseDesc = caseModel != null && caseModel.getDescription() != null && !caseModel.getDescription().isEmpty() ? caseModel.getDescription() : "No description provided";

        y = drawKeyValue(canvas, "Case ID:", "#" + caseIdStr, margin, y, labelPaint, bodyPaint);
        y = drawKeyValue(canvas, "Title:", caseTitle, margin, y, labelPaint, bodyPaint);
        y = drawKeyValue(canvas, "Status:", caseStatus, margin, y, labelPaint, bodyPaint);
        y = drawKeyValue(canvas, "Assigned Officer:", officerName, margin, y, labelPaint, bodyPaint);
        y = drawKeyValue(canvas, "Date:", caseDate, margin, y, labelPaint, bodyPaint);
        y = drawWrappedText(canvas, "Description: " + caseDesc, margin, y, contentWidth, bodyPaint);
        y += 12;

        // Evidence List Section
        canvas.drawText("EVIDENCE LIST (" + evidenceList.size() + ")", margin, y, sectionPaint);
        y += 6;
        canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint);
        y += 18;

        if (evidenceList.isEmpty()) {
            canvas.drawText("No evidence items selected for this case.", margin, y, bodyPaint);
            y += 18;
        } else {
            for (Evidence e : evidenceList) {
                if (y > pageHeight - 150) {
                    drawFooter(canvas, pageNum, pageWidth, pageHeight, headerSubPaint);
                    document.finishPage(page);
                    pageNum++;
                    page = document.startPage(new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create());
                    canvas = page.getCanvas();
                    y = margin + 10;
                }

                String evTitle = "#" + e.getId() + " - " + (e.getEvidence_name() != null ? e.getEvidence_name() : "Evidence");
                canvas.drawText(evTitle, margin, y, labelPaint);
                y += 15;
                String meta = "Type: " + (e.getEvidence_type() != null ? e.getEvidence_type() : "N/A")
                        + "  |  Timestamp: " + (e.getUploaded_at() != null ? e.getUploaded_at() : "N/A");
                canvas.drawText(meta, margin + 8, y, bodyPaint);
                y += 14;
                if (e.getDescription() != null && !e.getDescription().trim().isEmpty()) {
                    y = drawWrappedText(canvas, "Description: " + e.getDescription(), margin + 8, y, contentWidth - 8, bodyPaint);
                }

                if (e.getFile_path() != null && !e.getFile_path().isEmpty()) {
                    String urlStr = e.getFile_path().startsWith("http") ? e.getFile_path() : ApiClient.BASE_URL + e.getFile_path();
                    try (InputStream is = new URL(urlStr).openStream()) {
                        Bitmap bmp = BitmapFactory.decodeStream(is);
                        if (bmp != null) {
                            int maxW = contentWidth - 24;
                            int maxH = 160;
                            float scale = Math.min((float) maxW / bmp.getWidth(), (float) maxH / bmp.getHeight());
                            scale = Math.min(1f, scale);
                            int drawW = Math.max(1, (int) (bmp.getWidth() * scale));
                            int drawH = Math.max(1, (int) (bmp.getHeight() * scale));

                            if (y + drawH > pageHeight - 60) {
                                drawFooter(canvas, pageNum, pageWidth, pageHeight, headerSubPaint);
                                document.finishPage(page);
                                pageNum++;
                                page = document.startPage(new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create());
                                canvas = page.getCanvas();
                                y = margin + 10;
                            }
                            RectF dst = new RectF(margin + 8, y, margin + 8 + drawW, y + drawH);
                            canvas.drawBitmap(bmp, null, dst, null);
                            bmp.recycle();
                            y += drawH + 10;
                        }
                    } catch (Exception ex) {
                        Log.w(TAG, "Image thumbnail skipped: " + ex.getMessage());
                    }
                }
                y += 8;
            }
        }

        // Forensics Section (if any for this case)
        if (!forensicsList.isEmpty()) {
            if (y > pageHeight - 120) {
                drawFooter(canvas, pageNum, pageWidth, pageHeight, headerSubPaint);
                document.finishPage(page);
                pageNum++;
                page = document.startPage(new PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create());
                canvas = page.getCanvas();
                y = margin + 10;
            }
            canvas.drawText("FORENSICS ANALYSIS", margin, y, sectionPaint);
            y += 6;
            canvas.drawLine(margin, y, pageWidth - margin, y, dividerPaint);
            y += 18;
            for (Forensics f : forensicsList) {
                String line = "- " + f.getTool_type() + ": " + f.getAnalysis_result()
                        + " (Confidence: " + f.getConfidence_score() + ")";
                y = drawWrappedText(canvas, line, margin + 8, y, contentWidth - 8, bodyPaint);
                y += 4;
            }
        }

        drawFooter(canvas, pageNum, pageWidth, pageHeight, headerSubPaint);
        document.finishPage(page);
        return document;
    }

    private int drawKeyValue(Canvas canvas, String key, String value, int x, int y, Paint keyPaint, Paint valPaint) {
        canvas.drawText(key, x, y, keyPaint);
        canvas.drawText(value != null ? value : "N/A", x + 115, y, valPaint);
        return y + 16;
    }

    private int drawWrappedText(Canvas canvas, String text, int x, int y, int maxWidth, TextPaint paint) {
        if (text == null || text.isEmpty()) return y;
        String[] words = text.split("\\s+");
        StringBuilder line = new StringBuilder();
        for (String w : words) {
            String candidate = line.length() == 0 ? w : line + " " + w;
            if (paint.measureText(candidate) > maxWidth) {
                canvas.drawText(line.toString(), x, y, paint);
                y += 15;
                line = new StringBuilder(w);
            } else {
                line = new StringBuilder(candidate);
            }
        }
        if (line.length() > 0) {
            canvas.drawText(line.toString(), x, y, paint);
            y += 15;
        }
        return y;
    }

    private void drawFooter(Canvas canvas, int pageNum, int pageWidth, int pageHeight, Paint paint) {
        Paint footerPaint = new Paint(paint);
        footerPaint.setColor(0xFF757575);
        canvas.drawText("Cyber Shield Investigation Platform  |  Page " + pageNum, 28, pageHeight - 24, footerPaint);
    }

    @Override
    public boolean onNavigationItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();
        if (id == R.id.nav_dashboard) {
            NavigationHelper.navigateToHome(this);
        } else if (id == R.id.nav_cases) {
            startActivity(new Intent(this, CaseManagementActivity.class));
        } else if (id == R.id.nav_evidence) {
            startActivity(new Intent(this, EvidenceActivity.class));
        } else if (id == R.id.nav_forensics) {
            startActivity(new Intent(this, ForensicsActivity.class));
        } else if (id == R.id.nav_awareness) {
            startActivity(new Intent(this, AwarenessActivity.class));
        } else if (id == R.id.nav_tools) {
            startActivity(new Intent(this, ToolsActivity.class));
        } else if (id == R.id.nav_reports) {
            // Already on Reports
        } else if (id == R.id.nav_profile) {
            startActivity(new Intent(this, ProfileActivity.class));
        } else if (id == R.id.nav_logout) {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        }

        if (drawerLayout != null) {
            drawerLayout.closeDrawer(GravityCompat.START);
        }
        return true;
    }
}
