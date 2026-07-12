package com.example.musicplayer.model;

import java.io.Serializable;

public class Music implements Serializable {
    private long id;
    private long songId;
    private String title;
    private String artist;
    private String album;
    private String path;
    private String coverPath;
    private String coverUrl;
    private long duration;
    private long size;
    private int sourceType;
    private String searchId;
    private String downloadUrl;
    private long addTime;

    public static final int SOURCE_LOCAL = 0;
    public static final int SOURCE_DOWNLOADED = 1;
    public static final int SOURCE_ONLINE = 2;
    public static final int SOURCE_NETEASE = 3;

    public Music() {
        this.addTime = System.currentTimeMillis();
    }

    public long getId() { return id; }
    public void setId(long id) { this.id = id; }

    public long getSongId() { return songId; }
    public void setSongId(long songId) { this.songId = songId; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getArtist() { return artist; }
    public void setArtist(String artist) { this.artist = artist; }

    public String getAlbum() { return album; }
    public void setAlbum(String album) { this.album = album; }

    public String getPath() { return path; }
    public void setPath(String path) { this.path = path; }

    public String getCoverPath() { return coverPath; }
    public void setCoverPath(String coverPath) { this.coverPath = coverPath; }

    public String getCoverUrl() { return coverUrl; }
    public void setCoverUrl(String coverUrl) { this.coverUrl = coverUrl; }

    public long getDuration() { return duration; }
    public void setDuration(long duration) { this.duration = duration; }

    public long getSize() { return size; }
    public void setSize(long size) { this.size = size; }

    public int getSourceType() { return sourceType; }
    public void setSourceType(int sourceType) { this.sourceType = sourceType; }

    public String getSearchId() { return searchId; }
    public void setSearchId(String searchId) { this.searchId = searchId; }

    public String getDownloadUrl() { return downloadUrl; }
    public void setDownloadUrl(String downloadUrl) { this.downloadUrl = downloadUrl; }

    public long getAddTime() { return addTime; }
    public void setAddTime(long addTime) { this.addTime = addTime; }

    public String getDurationString() {
        if (duration <= 0) return "00:00";
        long totalSeconds = duration / 1000;
        long minutes = totalSeconds / 60;
        long seconds = totalSeconds % 60;
        return String.format("%02d:%02d", minutes, seconds);
    }

    public String getSizeString() {
        if (size <= 0) return "0KB";
        if (size < 1024) return size + "B";
        if (size < 1024 * 1024) return String.format("%.1fKB", size / 1024f);
        return String.format("%.1fMB", size / (1024f * 1024f));
    }
}
