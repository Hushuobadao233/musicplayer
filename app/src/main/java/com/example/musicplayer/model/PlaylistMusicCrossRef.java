package com.example.musicplayer.model;

public class PlaylistMusicCrossRef {
    private long playlistId;
    private long musicId;
    private long addTime;

    public PlaylistMusicCrossRef() {
        this.addTime = System.currentTimeMillis();
    }

    public PlaylistMusicCrossRef(long playlistId, long musicId) {
        this.playlistId = playlistId;
        this.musicId = musicId;
        this.addTime = System.currentTimeMillis();
    }

    public long getPlaylistId() { return playlistId; }
    public void setPlaylistId(long playlistId) { this.playlistId = playlistId; }

    public long getMusicId() { return musicId; }
    public void setMusicId(long musicId) { this.musicId = musicId; }

    public long getAddTime() { return addTime; }
    public void setAddTime(long addTime) { this.addTime = addTime; }
}
