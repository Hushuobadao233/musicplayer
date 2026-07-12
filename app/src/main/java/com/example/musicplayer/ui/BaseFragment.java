package com.example.musicplayer.ui;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.bumptech.glide.Glide;
import com.example.musicplayer.R;
import com.example.musicplayer.model.AppSettings;
import com.example.musicplayer.util.PrefsManager;

import com.example.musicplayer.util.GlideBlurTransformation;

public abstract class BaseFragment extends Fragment {

    protected PrefsManager prefs;
    protected View rootView;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PrefsManager.getInstance(requireContext());
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        if (rootView == null) {
            rootView = inflater.inflate(getLayoutId(), container, false);
            initViews(rootView);
        }
        return rootView;
    }

    protected abstract int getLayoutId();

    protected abstract void initViews(View view);

    protected void applyBackground(View bgView) {
        if (bgView == null) return;
        AppSettings settings = prefs.getAppSettings();
        if (settings.hasCustomBackground() && bgView instanceof android.widget.ImageView) {
            android.widget.ImageView iv = (android.widget.ImageView) bgView;
            iv.setVisibility(View.VISIBLE);
            android.widget.ImageView.ScaleType scaleType;
            switch (settings.getScaleType()) {
                case AppSettings.SCALE_FIT_CENTER:
                    scaleType = android.widget.ImageView.ScaleType.FIT_CENTER;
                    break;
                case AppSettings.SCALE_FIT_XY:
                    scaleType = android.widget.ImageView.ScaleType.FIT_XY;
                    break;
                default:
                    scaleType = android.widget.ImageView.ScaleType.CENTER_CROP;
            }
            iv.setScaleType(scaleType);
            if (settings.isBlurEnabled()) {
                Glide.with(this)
                        .load(settings.getBackgroundImagePath())
                        .transform(new GlideBlurTransformation(settings.getBlurRadius(), 4))
                        .into(iv);
            } else {
                Glide.with(this)
                        .load(settings.getBackgroundImagePath())
                        .into(iv);
            }
        }
    }
}
