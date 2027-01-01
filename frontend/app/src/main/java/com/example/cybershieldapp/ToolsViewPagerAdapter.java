package com.example.cybershieldapp;

import androidx.annotation.NonNull;
import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentActivity;
import androidx.viewpager2.adapter.FragmentStateAdapter;

public class ToolsViewPagerAdapter extends FragmentStateAdapter {

    public ToolsViewPagerAdapter(@NonNull FragmentActivity fragmentActivity) {
        super(fragmentActivity);
    }

    @NonNull
    @Override
    public Fragment createFragment(int position) {
        if (position == 1) {
            return new TaskManagerFragment();
        }
        return new QuickNotepadFragment();
    }

    @Override
    public int getItemCount() {
        return 2;
    }
}
