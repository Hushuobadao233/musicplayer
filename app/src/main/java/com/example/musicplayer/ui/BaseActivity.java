package com.example.musicplayer.ui;

import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.bumptech.glide.load.resource.bitmap.BitmapTransformation;
import com.example.musicplayer.R;
import com.example.musicplayer.model.AppSettings;
import com.example.musicplayer.util.PrefsManager;

import com.example.musicplayer.util.GlideBlurTransformation;

public class BaseActivity extends AppCompatActivity {

    protected PrefsManager prefs;
    private ImageView ivBackground;
    private View vMask;

    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = PrefsManager.getInstance(this);
    }

    @Override
    public void setContentView(int layoutResID) {
        FrameLayout root = new FrameLayout(this);
        root.setLayoutParams(new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT));

        ivBackground = new ImageView(this);
        ivBackground.setScaleType(ImageView.ScaleType.CENTER_CROP);
        FrameLayout.LayoutParams bgParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        ivBackground.setLayoutParams(bgParams);
        root.addView(ivBackground);

        vMask = new View(this);
        vMask.setBackgroundColor(0x00000000);
        FrameLayout.LayoutParams maskParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        vMask.setLayoutParams(maskParams);
        vMask.setAlpha(0f);
        root.addView(vMask);

        View contentView = LayoutInflater.from(this).inflate(layoutResID, root, false);
        FrameLayout.LayoutParams contentParams = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT);
        contentView.setLayoutParams(contentParams);
        root.addView(contentView);
        super.setContentView(root);
        applyBackground();
    }

    protected void applyBackground() {
        if (ivBackground == null) return;
        AppSettings settings = prefs.getAppSettings();
        if (settings.hasCustomBackground()) {
            ivBackground.setVisibility(View.VISIBLE);
            ImageView.ScaleType scaleType;
            switch (settings.getScaleType()) {
                case AppSettings.SCALE_FIT_CENTER:
                    scaleType = ImageView.ScaleType.FIT_CENTER;
                    break;
                case AppSettings.SCALE_FIT_XY:
                    scaleType = ImageView.ScaleType.FIT_XY;
                    break;
                default:
                    scaleType = ImageView.ScaleType.CENTER_CROP;
            }
            ivBackground.setScaleType(scaleType);
            if (settings.isBlurEnabled()) {
                Glide.with(this)
                        .load(settings.getBackgroundImagePath())
                        .transform(new GlideBlurTransformation(settings.getBlurRadius(), 4))
                        .into(ivBackground);
            } else {
                Glide.with(this)
                        .load(settings.getBackgroundImagePath())
                        .into(ivBackground);
            }
        } else {
            ivBackground.setVisibility(View.GONE);
            ivBackground.setImageDrawable(null);
        }
    }

    protected void toast(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_SHORT).show();
    }

    protected void toastLong(String msg) {
        Toast.makeText(this, msg, Toast.LENGTH_LONG).show();
    }
}
