package com.example.cybershieldapp;

import android.content.res.AssetFileDescriptor;
import android.util.Log;
import android.content.Context;
import android.graphics.Bitmap;

import org.pytorch.IValue;
import org.pytorch.Module;
import org.pytorch.Tensor;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;

public class DeepfakeClassifier {

    private Module model;
    private final float[] mean = {0.485f, 0.456f, 0.406f};
    private final float[] std = {0.229f, 0.224f, 0.225f};

    public DeepfakeClassifier(Context context) {
        model = Module.load(assetFilePath(context, "deepfake_model.pt"));
    }

    public String classify(Bitmap bitmap) {
        Bitmap resized = Bitmap.createScaledBitmap(bitmap, 224, 224, true);

        float[] inputData = bitmapToFloatArray(resized);

        Tensor inputTensor = Tensor.fromBlob(inputData, new long[]{1, 3, 224, 224});

        Tensor output = model.forward(IValue.from(inputTensor)).toTensor();

        float[] scores = output.getDataAsFloatArray();
        try {
            if (scores == null || scores.length == 0) {
                return "No output from model";
            }

            // If model returns two logits/scores, apply softmax to get probabilities
            if (scores.length >= 2) {
                float a = scores[0];
                float b = scores[1];
                // softmax
                double expA = Math.exp(a);
                double expB = Math.exp(b);
                double sum = expA + expB;
                double pReal = expA / sum;
                double pFake = expB / sum;
                String human = (pFake > pReal)
                        ? ("FAKE (" + ((int) (pFake * 100)) + "%)")
                        : ("REAL (" + ((int) (pReal * 100)) + "%)");
                String raw = String.format(" scores=[%.4f, %.4f]", a, b);
                return human + raw;
            }

            // If model returns a single score (e.g., sigmoid for fake probability)
            if (scores.length == 1) {
                float v = scores[0];
                // if value is logit, convert with sigmoid
                double prob = 1.0 / (1.0 + Math.exp(-v));
                String human = (prob > 0.5)
                        ? ("FAKE (" + ((int) (prob * 100)) + "%)")
                        : ("REAL (" + ((int) ((1 - prob) * 100)) + "%)");
                String raw = String.format(" score=%.6f", v);
                return human + raw;
            }

            // Fallback: show raw scores
            StringBuilder sb = new StringBuilder();
            sb.append("Scores:");
            for (float s : scores) sb.append(' ').append(s);
            return sb.toString();
        } catch (Exception e) {
            Log.e("DeepfakeClassifier", "Error during classification", e);
            return "Classification error: " + e.getMessage();
        }
    }

    private float[] bitmapToFloatArray(Bitmap bmp) {
        int width = bmp.getWidth();
        int height = bmp.getHeight();
        int[] pixels = new int[width * height];
        bmp.getPixels(pixels, 0, width, 0, 0, width, height);

        float[] result = new float[3 * width * height];
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            float r = ((p >> 16) & 0xFF) / 255f;
            float g = ((p >> 8) & 0xFF) / 255f;
            float b = (p & 0xFF) / 255f;

            result[i] = (r - mean[0]) / std[0];
            result[i + width * height] = (g - mean[1]) / std[1];
            result[i + 2 * width * height] = (b - mean[2]) / std[2];
        }
        return result;
    }

    private static String assetFilePath(Context context, String assetName) {
        File file = new File(context.getFilesDir(), assetName);
        if (file.exists() && file.length() > 0) {
            return file.getAbsolutePath();
        }

        try (InputStream is = context.getAssets().open(assetName);
             FileOutputStream fos = new FileOutputStream(file)) {

            byte[] buffer = new byte[4 * 1024];
            int read;
            while ((read = is.read(buffer)) != -1) {
                fos.write(buffer, 0, read);
            }
            fos.flush();
            return file.getAbsolutePath();

        } catch (Exception e) {
            throw new RuntimeException("Error loading asset file: " + assetName, e);
        }
    }
}
