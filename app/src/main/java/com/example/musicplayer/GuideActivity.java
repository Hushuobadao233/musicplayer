package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;
import androidx.viewpager2.widget.ViewPager2;

import com.example.musicplayer.ui.BaseActivity;
import com.google.android.material.button.MaterialButton;

import java.util.ArrayList;
import java.util.List;

public class GuideActivity extends BaseActivity {

    private ViewPager2 viewPager;
    private LinearLayout llDots;
    private MaterialButton btnNext;
    private TextView tvSkip;

    private List<GuidePage> pages;
    private GuideAdapter adapter;

    private static class GuidePage {
        int iconRes;
        String title;
        String desc;

        GuidePage(int iconRes, String title, String desc) {
            this.iconRes = iconRes;
            this.title = title;
            this.desc = desc;
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_guide);
        initViews();
        setupPages();
    }

    private void initViews() {
        viewPager = findViewById(R.id.view_pager);
        llDots = findViewById(R.id.ll_dots);
        btnNext = findViewById(R.id.btn_next);
        tvSkip = findViewById(R.id.tv_skip);

        tvSkip.setOnClickListener(v -> enterMain());
        btnNext.setOnClickListener(v -> {
            int current = viewPager.getCurrentItem();
            if (current < pages.size() - 1) {
                viewPager.setCurrentItem(current + 1, true);
            } else {
                enterMain();
            }
        });

        viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                super.onPageSelected(position);
                updateDots(position);
                if (position == pages.size() - 1) {
                    btnNext.setText(R.string.start_use);
                } else {
                    btnNext.setText("下一步");
                }
            }
        });
    }

    private void setupPages() {
        pages = new ArrayList<>();
        pages.add(new GuidePage(R.drawable.ic_home, getString(R.string.guide_title_1), getString(R.string.guide_desc_1)));
        pages.add(new GuidePage(R.drawable.ic_search, getString(R.string.guide_title_2), getString(R.string.guide_desc_2)));
        pages.add(new GuidePage(R.drawable.ic_favorite, getString(R.string.guide_title_3), getString(R.string.guide_desc_3)));

        adapter = new GuideAdapter();
        viewPager.setAdapter(adapter);
        createDots();
        updateDots(0);
    }

    private void createDots() {
        llDots.removeAllViews();
        for (int i = 0; i < pages.size(); i++) {
            View dot = new View(this);
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                    24, 6);
            params.setMargins(4, 0, 4, 0);
            dot.setLayoutParams(params);
            dot.setBackgroundResource(R.drawable.bg_oval_primary);
            dot.setAlpha(0.3f);
            llDots.addView(dot);
        }
    }

    private void updateDots(int position) {
        for (int i = 0; i < llDots.getChildCount(); i++) {
            View dot = llDots.getChildAt(i);
            ViewGroup.LayoutParams params = dot.getLayoutParams();
            if (i == position) {
                params.width = (int) (32 * getResources().getDisplayMetrics().density);
                dot.setAlpha(1f);
            } else {
                params.width = (int) (24 * getResources().getDisplayMetrics().density);
                dot.setAlpha(0.3f);
            }
            dot.setLayoutParams(params);
        }
    }

    private void enterMain() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private class GuideAdapter extends RecyclerView.Adapter<GuideAdapter.GuideViewHolder> {

        @NonNull
        @Override
        public GuideViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_guide, parent, false);
            return new GuideViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull GuideViewHolder holder, int position) {
            GuidePage page = pages.get(position);
            holder.ivIcon.setImageResource(page.iconRes);
            holder.tvTitle.setText(page.title);
            holder.tvDesc.setText(page.desc);
        }

        @Override
        public int getItemCount() {
            return pages.size();
        }

        class GuideViewHolder extends RecyclerView.ViewHolder {
            ImageView ivIcon;
            TextView tvTitle;
            TextView tvDesc;

            GuideViewHolder(View itemView) {
                super(itemView);
                ivIcon = itemView.findViewById(R.id.iv_icon);
                tvTitle = itemView.findViewById(R.id.tv_title);
                tvDesc = itemView.findViewById(R.id.tv_desc);
            }
        }
    }
}
