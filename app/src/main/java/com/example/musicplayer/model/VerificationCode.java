package com.example.musicplayer.model;

public class VerificationCode {
    private String phone;
    private String code;
    private long expireTime;
    private int purpose;

    public static final int PURPOSE_REGISTER = 1;
    public static final int PURPOSE_FORGOT_PASSWORD = 2;
    public static final int PURPOSE_CHANGE_PASSWORD = 3;

    public static final long VALID_DURATION = 5 * 60 * 1000L;

    public VerificationCode(String phone, int purpose) {
        this.phone = phone;
        this.purpose = purpose;
        this.code = generateCode();
        this.expireTime = System.currentTimeMillis() + VALID_DURATION;
    }

    private String generateCode() {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < 6; i++) {
            sb.append((int) (Math.random() * 10));
        }
        return sb.toString();
    }

    public String getPhone() { return phone; }
    public String getCode() { return code; }
    public long getExpireTime() { return expireTime; }
    public int getPurpose() { return purpose; }

    public boolean isExpired() {
        return System.currentTimeMillis() > expireTime;
    }

    public boolean matches(String phone, String code, int purpose) {
        return this.phone.equals(phone)
                && this.code.equals(code)
                && this.purpose == purpose
                && !isExpired();
    }

    public long getRemainingSeconds() {
        long remaining = expireTime - System.currentTimeMillis();
        return remaining > 0 ? remaining / 1000 : 0;
    }
}
