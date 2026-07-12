package com.example.musicplayer.model;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class Playlist implements Serializable {
    private long id;
    private String name;
    private String coverPath;
    private long userId;
    private long createTime;
    private int musicCount;
    private List<Music> musicList;

    public static final String FAVORITE_PLAYLIST_NAME = "我喜欢的音乐";

    public Playlist() {
        this.createTime = System.currentTimeMillis();
        this.musicList = new ArrayList<>();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getCoverPath() { return coverPath; }
    public void setCoverPath(String coverPath) { this.coverPath = coverPath; }

    public long getUserId() { return userId; }
    public void setUserId(long userId) { this.userId = userId; }

    public long getCreateTime() { return createTime; }
    public void setCreateTime(long createTime) { this.createTime = createTime; }

    public int getMusicCount() { return musicCount; }
    public void setMusicCount(int musicCount) { this.musicCount = musicCount; }

    public List<Music> getMusicList() { return musicList; }
    public void setMusicList(List<Music> musicList) {
        this.musicList = musicList;
        if (musicList != null) {
            this.musicCount = musicList.size();
        }
    }

    public boolean isFavoritePlaylist() {
        return FAVORITE_PLAYLIST_NAME.equals(name);
    }
}
