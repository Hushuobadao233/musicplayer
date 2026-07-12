package com.example.musicplayer.model;

public class AppSettings {
    private String backgroundImagePath;
    private int scaleType;
    private boolean blurEnabled;
    private int blurRadius;

    public static final int SCALE_FIT_CENTER = 0;
    public static final int SCALE_CENTER_CROP = 1;
    public static final int SCALE_FIT_XY = 2;

    public static final int DEFAULT_BLUR_RADIUS = 25;

    public AppSettings() {
        this.backgroundImagePath = "";
        this.scaleType = SCALE_CENTER_CROP;
        this.blurEnabled = false;
        this.blurRadius = DEFAULT_BLUR_RADIUS;
    }

    public String getBackgroundImagePath() { return backgroundImagePath; }
    public void setBackgroundImagePath(String backgroundImagePath) { this.backgroundImagePath = backgroundImagePath; }

    public int getScaleType() { return scaleType; }
    public void setScaleType(int scaleType) { this.scaleType = scaleType; }

    public boolean isBlurEnabled() { return blurEnabled; }
    public void setBlurEnabled(boolean blurEnabled) { this.blurEnabled = blurEnabled; }

    public int getBlurRadius() { return blurRadius; }
    public void setBlurRadius(int blurRadius) { this.blurRadius = blurRadius; }

    public boolean hasCustomBackground() {
        return backgroundImagePath != null && !backgroundImagePath.isEmpty();
    }
}
