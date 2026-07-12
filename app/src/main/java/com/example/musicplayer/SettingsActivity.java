package com.example.musicplayer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.TextView;

import androidx.appcompat.widget.SwitchCompat;

import com.bumptech.glide.Glide;
import com.example.musicplayer.model.AppSettings;
import com.example.musicplayer.ui.BaseActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;

import com.example.musicplayer.util.GlideBlurTransformation;

public class SettingsActivity extends BaseActivity {

    private static final int REQ_PICK_IMAGE = 3001;

    private ImageView ivBack, ivPreviewBg;
    private TextView tvScaleFill, tvScaleCenter, tvScaleStretch;
    private TextView tvSave, tvRadiusValue;
    private SeekBar sbBlur;
    private SwitchCompat swBlur;
    private LinearLayout llPickImage, llClearImage;
    private AppSettings settings;
    private String pendingImagePath;
    private int pendingScaleType;
    private boolean pendingBlurEnabled;
    private int pendingBlurRadius;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);
        initViews();
        loadSettings();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivPreviewBg = findViewById(R.id.iv_preview_bg);
        tvScaleFill = findViewById(R.id.tv_scale_fill);
        tvScaleCenter = findViewById(R.id.tv_scale_center);
        tvScaleStretch = findViewById(R.id.tv_scale_stretch);
        tvSave = findViewById(R.id.tv_save);
        tvRadiusValue = findViewById(R.id.tv_radius_value);
        sbBlur = findViewById(R.id.sb_blur);
        swBlur = findViewById(R.id.sw_blur);
        llPickImage = findViewById(R.id.ll_pick_image);
        llClearImage = findViewById(R.id.ll_clear_image);

        ivBack.setOnClickListener(v -> finish());
        llPickImage.setOnClickListener(v -> pickImage());
        llClearImage.setOnClickListener(v -> clearImage());
        tvSave.setOnClickListener(v -> saveSettings());

        tvScaleFill.setOnClickListener(v -> selectScale(AppSettings.SCALE_CENTER_CROP));
        tvScaleCenter.setOnClickListener(v -> selectScale(AppSettings.SCALE_FIT_CENTER));
        tvScaleStretch.setOnClickListener(v -> selectScale(AppSettings.SCALE_FIT_XY));

        swBlur.setOnCheckedChangeListener((btn, checked) -> {
            pendingBlurEnabled = checked;
            updatePreview();
        });
        sbBlur.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                int radius = Math.max(1, progress);
                pendingBlurRadius = radius;
                tvRadiusValue.setText(String.valueOf(radius));
                if (fromUser) updatePreview();
            }
            @Override public void onStartTrackingTouch(SeekBar seekBar) {}
            @Override public void onStopTrackingTouch(SeekBar seekBar) {}
        });
    }

    private void loadSettings() {
        settings = prefs.getAppSettings();
        pendingImagePath = settings.getBackgroundImagePath();
        pendingScaleType = settings.getScaleType();
        pendingBlurEnabled = settings.isBlurEnabled();
        pendingBlurRadius = settings.getBlurRadius();
        if (pendingBlurRadius < 1) pendingBlurRadius = 1;
        selectScale(pendingScaleType);
        swBlur.setChecked(pendingBlurEnabled);
        sbBlur.setProgress(pendingBlurRadius);
        tvRadiusValue.setText(String.valueOf(pendingBlurRadius));
        updatePreview();
    }

    private void selectScale(int scaleType) {
        pendingScaleType = scaleType;
        TextView[] tabs = {tvScaleFill, tvScaleCenter, tvScaleStretch};
        int[] ids = {AppSettings.SCALE_CENTER_CROP, AppSettings.SCALE_FIT_CENTER, AppSettings.SCALE_FIT_XY};
        for (int i = 0; i < tabs.length; i++) {
            if (ids[i] == scaleType) {
                tabs[i].setBackgroundResource(R.drawable.bg_oval_primary);
                tabs[i].setTextColor(getResources().getColor(R.color.white));
            } else {
                tabs[i].setBackgroundResource(R.drawable.bg_button_secondary);
                tabs[i].setTextColor(getResources().getColor(R.color.text_primary));
            }
        }
        updatePreview();
    }

    private void pickImage() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "选择背景图片"), REQ_PICK_IMAGE);
    }

    private void clearImage() {
        pendingImagePath = null;
        updatePreview();
        toast("已清除背景图片");
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_IMAGE && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String saved = copyToBackgroundDir(uri);
            if (saved != null) {
                pendingImagePath = saved;
                updatePreview();
            } else {
                toast("图片保存失败");
            }
        }
    }

    private String copyToBackgroundDir(Uri uri) {
        try {
            File dir = new File(getFilesDir(), "backgrounds");
            if (!dir.exists()) dir.mkdirs();
            File target = new File(dir, "bg_" + System.currentTimeMillis() + ".jpg");
            InputStream is = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(target);
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
            is.close();
            fos.close();
            return target.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    private void updatePreview() {
        if (pendingImagePath == null || pendingImagePath.isEmpty()) {
            ivPreviewBg.setVisibility(ImageView.GONE);
            return;
        }
        ivPreviewBg.setVisibility(ImageView.VISIBLE);
        ImageView.ScaleType scaleType;
        switch (pendingScaleType) {
            case AppSettings.SCALE_FIT_CENTER:
                scaleType = ImageView.ScaleType.FIT_CENTER; break;
            case AppSettings.SCALE_FIT_XY:
                scaleType = ImageView.ScaleType.FIT_XY; break;
            default: scaleType = ImageView.ScaleType.CENTER_CROP;
        }
        ivPreviewBg.setScaleType(scaleType);
        File file = new File(pendingImagePath);
        if (pendingBlurEnabled) {
            Glide.with(this).load(file)
                    .transform(new GlideBlurTransformation(pendingBlurRadius, 4))
                    .into(ivPreviewBg);
        } else {
            Glide.with(this).load(file).into(ivPreviewBg);
        }
    }

    private void saveSettings() {
        settings.setBackgroundImagePath(pendingImagePath);
        settings.setScaleType(pendingScaleType);
        settings.setBlurEnabled(pendingBlurEnabled);
        settings.setBlurRadius(pendingBlurRadius);
        prefs.saveAppSettings(settings);
        toast("设置已保存，返回主页后生效");
        finish();
    }
}
