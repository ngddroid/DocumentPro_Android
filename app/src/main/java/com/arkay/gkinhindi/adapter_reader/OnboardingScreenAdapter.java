package com.arkay.gkinhindi.adapter_reader;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.arkay.gkinhindi.R;

import java.util.List;

public class OnboardingScreenAdapter extends RecyclerView.Adapter<OnboardingScreenAdapter.ViewHolder> {

    public List<? extends View> list_OnboardingScreen;

    public OnboardingScreenAdapter() {
        setHasStableIds(true);
    }

    @Override
    public int getItemCount() {
        return list_OnboardingScreen != null ? list_OnboardingScreen.size() : 0;
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public int getItemViewType(int position) {
        return position;
    }

    @NonNull
    @Override
    public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent,
                                         int viewType) {

        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.layout_empty,
                        parent,
                        false);

        return new ViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ViewHolder holder,
                                 int position) {

        if (list_OnboardingScreen == null || position < 0 || position >= list_OnboardingScreen.size()) {
            return;
        }

        View pageView = list_OnboardingScreen.get(position);
        if (pageView == null) return;

        // Safely detach view from any prior parent to prevent IllegalStateException and blank screens
        if (pageView.getParent() instanceof ViewGroup) {
            ((ViewGroup) pageView.getParent()).removeView(pageView);
        }

        ViewGroup viewGroup_OnboardingScreen = holder.viewGroup_OnboardingScreen;
        if (viewGroup_OnboardingScreen != null) {
            viewGroup_OnboardingScreen.removeAllViews();

            ViewGroup.LayoutParams lp = pageView.getLayoutParams();
            if (lp == null) {
                lp = new ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT
                );
            } else {
                lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
                lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            }
            pageView.setLayoutParams(lp);

            viewGroup_OnboardingScreen.addView(pageView);
        }
    }

    @Override
    public void onViewRecycled(@NonNull ViewHolder holder) {
        super.onViewRecycled(holder);
        if (holder.viewGroup_OnboardingScreen != null) {
            holder.viewGroup_OnboardingScreen.removeAllViews();
        }
    }

    public static class ViewHolder extends RecyclerView.ViewHolder {

        ViewGroup viewGroup_OnboardingScreen;

        public ViewHolder(@NonNull View itemView) {
            super(itemView);

            viewGroup_OnboardingScreen =
                    itemView.findViewById(R.id.empty);
        }
    }
}