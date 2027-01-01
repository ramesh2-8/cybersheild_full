package com.example.cybershieldapp;

import android.content.Context;
import android.database.Cursor;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.provider.OpenableColumns;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.exifinterface.media.ExifInterface;
import androidx.fragment.app.Fragment;

import java.io.InputStream;
import java.util.Locale;

public class MetadataViewerFragment extends Fragment {

    private TextView metadataText;

    private final ActivityResultLauncher<String> pickImageLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    readMetadata(uri);
                }
            });

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_metadata_viewer, container, false);

        metadataText = view.findViewById(R.id.metadata_text);

        View uploadArea = view.findViewById(R.id.upload_area);
        uploadArea.setOnClickListener(v -> {
            try {
                pickImageLauncher.launch("image/*");
            } catch (Exception e) {
                Toast.makeText(requireContext(), "Unable to open image picker: " + e.getMessage(), Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }

    private void readMetadata(Uri imageUri) {
        if (imageUri == null || !isAdded()) return;
        Context context = requireContext();

        try {
            String fileName = getFileName(context, imageUri);

            String camera = null;
            String date = null;
            String width = null;
            String height = null;
            String orientation = null;
            String locationStr = null;

            try (InputStream inputStream = context.getContentResolver().openInputStream(imageUri)) {
                if (inputStream == null) {
                    metadataText.setText("Failed to open image stream");
                    return;
                }
                ExifInterface exif = new ExifInterface(inputStream);

                String make = exif.getAttribute(ExifInterface.TAG_MAKE);
                String model = exif.getAttribute(ExifInterface.TAG_MODEL);
                if (make != null && model != null) {
                    camera = model.toLowerCase(Locale.ROOT).startsWith(make.toLowerCase(Locale.ROOT))
                            ? model
                            : make + " " + model;
                } else {
                    camera = model != null ? model : make;
                }

                date = exif.getAttribute(ExifInterface.TAG_DATETIME_ORIGINAL);
                if (date == null) date = exif.getAttribute(ExifInterface.TAG_DATETIME);

                width = exif.getAttribute(ExifInterface.TAG_IMAGE_WIDTH);
                if (width == null || "0".equals(width)) {
                    width = exif.getAttribute(ExifInterface.TAG_PIXEL_X_DIMENSION);
                }

                height = exif.getAttribute(ExifInterface.TAG_IMAGE_LENGTH);
                if (height == null || "0".equals(height)) {
                    height = exif.getAttribute(ExifInterface.TAG_PIXEL_Y_DIMENSION);
                }

                orientation = exif.getAttribute(ExifInterface.TAG_ORIENTATION);

                double[] latLong = exif.getLatLong();
                if (latLong != null) {
                    locationStr = String.format(Locale.US, "%.6f, %.6f", latLong[0], latLong[1]);
                }
            }

            if (width == null || "0".equals(width) || height == null || "0".equals(height)) {
                try (InputStream boundsStream = context.getContentResolver().openInputStream(imageUri)) {
                    if (boundsStream != null) {
                        BitmapFactory.Options opts = new BitmapFactory.Options();
                        opts.inJustDecodeBounds = true;
                        BitmapFactory.decodeStream(boundsStream, null, opts);
                        if (opts.outWidth > 0 && opts.outHeight > 0) {
                            width = String.valueOf(opts.outWidth);
                            height = String.valueOf(opts.outHeight);
                        }
                    }
                }
            }

            String metadata =
                    "📄 File: " + value(fileName) + "\n\n" +
                    "📷 Camera: " + value(camera) + "\n\n" +
                    "📅 Date Taken: " + value(date) + "\n\n" +
                    "📐 Width: " + value(width) + "\n" +
                    "📐 Height: " + value(height) + "\n\n" +
                    "📍 Location: " + value(locationStr) + "\n\n" +
                    "🔄 Orientation: " + value(orientation);

            metadataText.setText(metadata);

        } catch (Exception e) {
            metadataText.setText("Failed to read metadata: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private String getFileName(Context context, Uri uri) {
        String name = null;
        if ("content".equals(uri.getScheme())) {
            try (Cursor cursor = context.getContentResolver().query(uri, null, null, null, null)) {
                if (cursor != null && cursor.moveToFirst()) {
                    int index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME);
                    if (index >= 0) name = cursor.getString(index);
                }
            } catch (Exception ignored) {}
        }
        if (name == null) name = uri.getLastPathSegment();
        return name;
    }

    private String value(String v) {
        return (v == null || v.trim().isEmpty()) ? "Not Available" : v;
    }
}
