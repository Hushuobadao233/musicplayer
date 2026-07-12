package com.example.musicplayer.model;

public class User {
    private long id;
    private String phone;
    private String password;
    private String nickname;
    private String avatarPath;
    private String birthday;
    private int gender;
    private long createTime;
    private boolean isNewUser;

    public static final int GENDER_SECRET = 0;
    public static final int GENDER_MALE = 1;
    public static final int GENDER_FEMALE = 2;

    public User() {
        this.gender = GENDER_SECRET;
        this.birthday = "";
        this.avatarPath = "";
        this.createTime = System.currentTimeMillis();
        this.isNewUser = true;
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }

    public String getNickname() { return nickname; }
    public void setNickname(String nickname) { this.nickname = nickname; }

    public String getAvatarPath() { return avatarPath; }
    public void setAvatarPath(String avatarPath) { this.avatarPath = avatarPath; }

    public String getBirthday() { return birthday; }
    public void setBirthday(String birthday) { this.birthday = birthday; }

    public int getGender() { return gender; }
    public void setGender(int gender) { this.gender = gender; }

    public long getCreateTime() { return createTime; }
    public void setCreateTime(long createTime) { this.createTime = createTime; }

    public boolean isNewUser() { return isNewUser; }
    public void setNewUser(boolean newUser) { isNewUser = newUser; }

    public String getGenderString() {
        switch (gender) {
            case GENDER_MALE: return "男";
            case GENDER_FEMALE: return "女";
            default: return "不愿透露";
        }
    }
}
