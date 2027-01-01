package com.example.cybershieldapp;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.example.cybershieldapp.models.Evidence;
import com.bumptech.glide.Glide;
import com.example.cybershieldapp.network.ApiClient;

public class EvidenceDetailActivity extends AppCompatActivity {
    public static final String EXTRA_EVIDENCE = "extra_evidence";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_evidence_detail);
        NavigationHelper.setupBackToHome(this);
        NavigationHelper.applyStatusBarSafeArea(findViewById(android.R.id.content));
        NavigationHelper.setupToolbarBackToHome(this, findViewById(R.id.toolbar));

        ImageView image = findViewById(R.id.detail_image);
        TextView name = findViewById(R.id.detail_name);
        TextView type = findViewById(R.id.detail_type);
        TextView desc = findViewById(R.id.detail_description);
        TextView date = findViewById(R.id.detail_date);

        Evidence e = (Evidence) getIntent().getSerializableExtra(EXTRA_EVIDENCE);
        if (e != null) {
            name.setText(e.getEvidence_name());
            type.setText(e.getEvidence_type());
            desc.setText(e.getDescription() != null ? e.getDescription() : "");
            date.setText(e.getUploaded_at() != null ? e.getUploaded_at() : "");

            String path = e.getFile_path();
            if (path != null && !path.isEmpty()) {
                // If server returns relative path, prepend base URL
                if (!path.startsWith("http")) {
                    path = ApiClient.BASE_URL + path;
                }
                Glide.with(this)
                        .load(path)
                        .placeholder(R.drawable.ic_evidence)
                        .fitCenter()
                        .into(image);
            }
        }
    }
}
