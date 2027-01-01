package com.example.cybershieldapp;

import android.app.Activity;
import android.content.Intent;
import android.view.View;
import android.view.ViewGroup;

import androidx.activity.ComponentActivity;
import androidx.activity.OnBackPressedCallback;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.appcompat.widget.Toolbar;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * Reusable global back-navigation helper that routes module and sub-screen
 * back actions directly to the Main Dashboard (DashboardActivity).
 */
public final class NavigationHelper {

    private NavigationHelper() {
    }

    /**
     * Navigates directly to DashboardActivity, clearing any intermediate activities
     * above it and reusing the existing DashboardActivity instance.
     */
    public static void navigateToHome(@NonNull Activity activity) {
        if (activity instanceof DashboardActivity) {
            return;
        }
        Intent intent = new Intent(activity, DashboardActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        activity.startActivity(intent);
        activity.finish();
    }

    /**
     * Registers an OnBackPressedDispatcher callback so pressing the Android
     * hardware/system Back button navigates directly to the Home Page.
     */
    public static void setupBackToHome(@NonNull ComponentActivity activity) {
        activity.getOnBackPressedDispatcher().addCallback(activity, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                navigateToHome(activity);
            }
        });
    }

    /**
     * Attaches a navigation click listener to a Toolbar (without a DrawerLayout toggle)
     * so pressing the toolbar Back button navigates directly to the Home Page.
     */
    public static void setupToolbarBackToHome(@NonNull Activity activity, @Nullable Toolbar toolbar) {
        if (toolbar != null) {
            toolbar.setNavigationOnClickListener(v -> navigateToHome(activity));
        }
    }

    /**
     * Applies status bar top padding to the target header/root view so it never
     * overlaps the device status bar, notch, or battery/time indicators.
     */
    public static void applyStatusBarSafeArea(@Nullable View targetView) {
        if (targetView == null) return;
        final int initialLeft = targetView.getPaddingLeft();
        final int initialTop = targetView.getPaddingTop();
        final int initialRight = targetView.getPaddingRight();
        final int initialBottom = targetView.getPaddingBottom();
        final ViewGroup.LayoutParams initialLp = targetView.getLayoutParams();
        final int initialHeight = (initialLp != null && initialLp.height > 0) ? initialLp.height : -1;

        ViewCompat.setOnApplyWindowInsetsListener(targetView, (v, insets) -> {
            Insets statusBars = insets.getInsets(WindowInsetsCompat.Type.statusBars());
            v.setPadding(initialLeft, initialTop + statusBars.top, initialRight, initialBottom);
            if (initialHeight > 0) {
                ViewGroup.LayoutParams lp = v.getLayoutParams();
                if (lp != null && lp.height != initialHeight + statusBars.top) {
                    lp.height = initialHeight + statusBars.top;
                    v.setLayoutParams(lp);
                }
            }
            return insets;
        });
    }
}
