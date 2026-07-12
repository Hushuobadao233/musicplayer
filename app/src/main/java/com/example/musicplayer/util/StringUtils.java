package com.example.musicplayer.util;

import android.text.TextUtils;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.Random;

public class StringUtils {

    public static boolean isValidPhone(String phone) {
        if (TextUtils.isEmpty(phone)) return false;
        return phone.matches("^1[3-9]\\d{9}$");
    }

    public static boolean isValidPassword(String password) {
        if (TextUtils.isEmpty(password)) return false;
        return password.length() >= 6 && password.length() <= 20;
    }

    public static boolean isValidVerificationCode(String code) {
        if (TextUtils.isEmpty(code)) return false;
        return code.matches("^\\d{6}$");
    }

    public static String md5(String input) {
        try {
            MessageDigest md = MessageDigest.getInstance("MD5");
            byte[] digest = md.digest(input.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            return String.valueOf(input.hashCode());
        }
    }

    private static final String[] NICKNAME_PREFIXES = {
            "快乐", "阳光", "可爱", "温柔", "勇敢", "聪明", "善良", "帅气",
            "机智", "浪漫", "天真", "酷酷", "懒懒", "甜甜", "元气", "追梦"
    };

    private static final String[] NICKNAME_SUFFIXES = {
            "小熊", "海豚", "月亮", "星星", "云朵", "兔子", "猫咪", "鲸鱼",
            "向日葵", "彩虹", "糖果", "泡泡", "音符", "枫叶", "蝴蝶", "少年"
    };

    public static String generateRandomNickname() {
        Random random = new Random();
        String prefix = NICKNAME_PREFIXES[random.nextInt(NICKNAME_PREFIXES.length)];
        String suffix = NICKNAME_SUFFIXES[random.nextInt(NICKNAME_SUFFIXES.length)];
        int num = random.nextInt(1000);
        return prefix + suffix + num;
    }

    public static String getFileExtension(String path) {
        if (TextUtils.isEmpty(path)) return "";
        int dotIndex = path.lastIndexOf('.');
        if (dotIndex >= 0 && dotIndex < path.length() - 1) {
            return path.substring(dotIndex + 1).toLowerCase();
        }
        return "";
    }

    public static boolean isMusicFile(String path) {
        String ext = getFileExtension(path);
        return "mp3".equals(ext) || "wav".equals(ext) || "flac".equals(ext)
                || "aac".equals(ext) || "ogg".equals(ext) || "m4a".equals(ext);
    }
}
