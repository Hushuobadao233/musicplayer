package com.example.musicplayer;

import android.app.Service;
import android.content.Intent;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Binder;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;

import com.example.musicplayer.model.Music;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

public class MusicService extends Service {

    private MediaPlayer mediaPlayer;
    private final IBinder binder = new MusicBinder();
    private List<Music> playList = new ArrayList<>();
    private int currentIndex = -1;
    private int playMode = 0;
    private boolean isPreparing = false;
    private Handler progressHandler;
    private Runnable progressRunnable;
    private OnProgressListener progressListener;
    private OnPlayStateListener playStateListener;

    public static final int MODE_LIST_LOOP = 0;
    public static final int MODE_SINGLE_LOOP = 1;
    public static final int MODE_RANDOM = 2;

    public interface OnProgressListener {
        void onProgress(int current, int total);
    }

    public interface OnPlayStateListener {
        void onPlayStateChanged(boolean isPlaying, Music music);
    }

    public class MusicBinder extends Binder {
        public MusicService getService() {
            return MusicService.this;
        }
    }

    @Override
    public void onCreate() {
        super.onCreate();
        mediaPlayer = new MediaPlayer();
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build());
        }
        mediaPlayer.setLooping(false);
        mediaPlayer.setOnCompletionListener(mp -> onMusicCompleted());
        mediaPlayer.setOnPreparedListener(mp -> {
            isPreparing = false;
            mp.start();
            notifyPlayState();
            startProgressUpdate();
        });
        mediaPlayer.setOnErrorListener((mp, what, extra) -> {
            isPreparing = false;
            return true;
        });
        progressHandler = new Handler();
        progressRunnable = new Runnable() {
            @Override
            public void run() {
                if (progressListener != null && mediaPlayer != null && mediaPlayer.isPlaying()) {
                    try {
                        progressListener.onProgress(mediaPlayer.getCurrentPosition(), mediaPlayer.getDuration());
                    } catch (Exception ignored) {
                    }
                }
                progressHandler.postDelayed(this, 500);
            }
        };
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return binder;
    }

    public void setPlayList(List<Music> list, int index) {
        if (list == null || list.isEmpty()) return;
        this.playList = new ArrayList<>(list);
        this.currentIndex = Math.max(0, Math.min(index, playList.size() - 1));
        playCurrent();
    }

    public void playSingle(Music music) {
        if (music == null) return;
        List<Music> newList = new ArrayList<>();
        newList.add(music);
        setPlayList(newList, 0);
    }

    public void addToNext(Music music) {
        if (music == null) return;
        int insertIndex = currentIndex + 1;
        if (insertIndex >= playList.size()) {
            playList.add(music);
        } else {
            playList.add(insertIndex, music);
        }
    }

    private void playCurrent() {
        if (currentIndex < 0 || currentIndex >= playList.size()) return;
        Music music = playList.get(currentIndex);
        if (music.getPath() == null && music.getDownloadUrl() == null) return;
        try {
            isPreparing = true;
            mediaPlayer.reset();
            if (music.getPath() != null && !music.getPath().isEmpty()) {
                mediaPlayer.setDataSource(music.getPath());
            } else {
                mediaPlayer.setDataSource(music.getDownloadUrl());
            }
            mediaPlayer.prepareAsync();
            notifyPlayState();
        } catch (IOException | IllegalStateException e) {
            isPreparing = false;
            e.printStackTrace();
        }
    }

    public void play() {
        if (mediaPlayer == null) return;
        if (isPreparing) return;
        if (currentIndex >= 0 && currentIndex < playList.size() && !mediaPlayer.isPlaying()) {
            mediaPlayer.start();
            notifyPlayState();
            startProgressUpdate();
        }
    }

    public void pause() {
        if (mediaPlayer != null && mediaPlayer.isPlaying()) {
            mediaPlayer.pause();
            notifyPlayState();
            stopProgressUpdate();
        }
    }

    public void togglePlay() {
        if (isPlaying()) {
            pause();
        } else {
            play();
        }
    }

    public boolean isPlaying() {
        try {
            return mediaPlayer != null && mediaPlayer.isPlaying();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPreparing() {
        return isPreparing;
    }

    public void next() {
        if (playList.isEmpty()) return;
        if (playMode == MODE_RANDOM) {
            currentIndex = (int) (Math.random() * playList.size());
        } else {
            currentIndex = (currentIndex + 1) % playList.size();
        }
        playCurrent();
    }

    public void previous() {
        if (playList.isEmpty()) return;
        if (playMode == MODE_RANDOM) {
            currentIndex = (int) (Math.random() * playList.size());
        } else {
            currentIndex = (currentIndex - 1 + playList.size()) % playList.size();
        }
        playCurrent();
    }

    private void onMusicCompleted() {
        stopProgressUpdate();
        if (playMode == MODE_SINGLE_LOOP) {
            playCurrent();
        } else {
            next();
        }
    }

    public void seekTo(int position) {
        if (mediaPlayer != null) {
            try {
                mediaPlayer.seekTo(position);
            } catch (Exception ignored) {
            }
        }
    }

    public int getCurrentPosition() {
        try {
            return mediaPlayer != null ? mediaPlayer.getCurrentPosition() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public int getDuration() {
        try {
            return mediaPlayer != null ? mediaPlayer.getDuration() : 0;
        } catch (Exception e) {
            return 0;
        }
    }

    public Music getCurrentMusic() {
        if (currentIndex >= 0 && currentIndex < playList.size()) {
            return playList.get(currentIndex);
        }
        return null;
    }

    public int getPlayMode() { return playMode; }

    public void setPlayMode(int mode) {
        this.playMode = mode;
        if (mediaPlayer != null) {
            mediaPlayer.setLooping(mode == MODE_SINGLE_LOOP);
        }
    }

    public void setProgressListener(OnProgressListener listener) {
        this.progressListener = listener;
    }

    public void setPlayStateListener(OnPlayStateListener listener) {
        this.playStateListener = listener;
    }

    private void notifyPlayState() {
        if (playStateListener != null) {
            playStateListener.onPlayStateChanged(isPlaying() || isPreparing, getCurrentMusic());
        }
    }

    private void startProgressUpdate() {
        progressHandler.removeCallbacks(progressRunnable);
        progressHandler.postDelayed(progressRunnable, 500);
    }

    private void stopProgressUpdate() {
        progressHandler.removeCallbacks(progressRunnable);
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        stopProgressUpdate();
        if (mediaPlayer != null) {
            mediaPlayer.stop();
            mediaPlayer.release();
            mediaPlayer = null;
        }
    }
}
