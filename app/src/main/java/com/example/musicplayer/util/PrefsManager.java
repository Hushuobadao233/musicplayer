package com.example.musicplayer.util;

import android.content.Context;
import android.content.SharedPreferences;

import com.example.musicplayer.model.AppSettings;
import com.example.musicplayer.model.User;
import com.google.gson.Gson;

public class PrefsManager {

    private static final String PREFS_NAME = "music_player_prefs";
    private static final String KEY_CURRENT_USER_ID = "current_user_id";
    private static final String KEY_REMEMBER_USER = "remember_user";
    private static final String KEY_REMEMBER_PHONE = "remember_phone";
    private static final String KEY_REMEMBER_PASSWORD = "remember_password";
    private static final String KEY_APP_SETTINGS = "app_settings";
    private static final String KEY_LAST_CODE = "last_verification_code";

    private final SharedPreferences prefs;
    private final Gson gson;
    private static PrefsManager instance;

    private PrefsManager(Context context) {
        prefs = context.getApplicationContext()
                .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        gson = new Gson();
    }

    public static synchronized PrefsManager getInstance(Context context) {
        if (instance == null) {
            instance = new PrefsManager(context);
        }
        return instance;
    }

    public long getCurrentUserId() {
        return prefs.getLong(KEY_CURRENT_USER_ID, -1);
    }

    public void setCurrentUserId(long userId) {
        prefs.edit().putLong(KEY_CURRENT_USER_ID, userId).apply();
    }

    public void clearCurrentUser() {
        prefs.edit().remove(KEY_CURRENT_USER_ID).apply();
    }

    public boolean isRememberUser() {
        return prefs.getBoolean(KEY_REMEMBER_USER, false);
    }

    public void setRememberUser(boolean remember) {
        prefs.edit().putBoolean(KEY_REMEMBER_USER, remember).apply();
    }

    public String getRememberPhone() {
        return prefs.getString(KEY_REMEMBER_PHONE, "");
    }

    public void setRememberPhone(String phone) {
        prefs.edit().putString(KEY_REMEMBER_PHONE, phone).apply();
    }

    public String getRememberPassword() {
        return prefs.getString(KEY_REMEMBER_PASSWORD, "");
    }

    public void setRememberPassword(String password) {
        prefs.edit().putString(KEY_REMEMBER_PASSWORD, password).apply();
    }

    public void clearRemember() {
        prefs.edit()
                .remove(KEY_REMEMBER_USER)
                .remove(KEY_REMEMBER_PHONE)
                .remove(KEY_REMEMBER_PASSWORD)
                .apply();
    }

    public AppSettings getAppSettings() {
        String json = prefs.getString(KEY_APP_SETTINGS, "");
        if (json.isEmpty()) {
            return new AppSettings();
        }
        try {
            return gson.fromJson(json, AppSettings.class);
        } catch (Exception e) {
            return new AppSettings();
        }
    }

    public void saveAppSettings(AppSettings settings) {
        String json = gson.toJson(settings);
        prefs.edit().putString(KEY_APP_SETTINGS, json).apply();
    }

    public void saveLastCode(String codeJson) {
        prefs.edit().putString(KEY_LAST_CODE, codeJson).apply();
    }

    public String getLastCode() {
        return prefs.getString(KEY_LAST_CODE, "");
    }

    public void clearLastCode() {
        prefs.edit().remove(KEY_LAST_CODE).apply();
    }

    public void saveRememberCredentials(User user, boolean remember) {
        setRememberUser(remember);
        if (remember) {
            setRememberPhone(user.getPhone());
            setRememberPassword(user.getPassword());
        } else {
            clearRemember();
        }
    }

    public void clearLogin() {
        clearCurrentUser();
        clearRemember();
    }
}
