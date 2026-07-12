package com.example.musicplayer;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;

import com.example.musicplayer.util.GlideBlurTransformation;

public class PlayerActivity extends BaseActivity implements MusicService.OnProgressListener, MusicService.OnPlayStateListener {

    private ImageView ivBack, ivMore, ivCover, ivBgBlur, ivLike, ivAddPlaylist, ivDownload,
            ivMode, ivPrevious, ivPlayPause, ivNext, ivPlaylist;
    private TextView tvTitle, tvArtist, tvCurrentTime, tvTotalTime;
    private SeekBar seekBar;
    private View llPlayPause;

    private MusicService musicService;
    private boolean serviceBound = false;
    private PlaylistDao playlistDao;
    private long userId;
    private Music currentMusic;

    private final ServiceConnection serviceConn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            serviceBound = true;
            musicService.setProgressListener(PlayerActivity.this);
            musicService.setPlayStateListener(PlayerActivity.this);
            updateUI(musicService.getCurrentMusic(), musicService.isPlaying());
        }

        @Override
        public void onServiceDisconnected(ComponentName name) {
            serviceBound = false;
            musicService = null;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_player);
        userId = prefs.getCurrentUserId();
        playlistDao = new PlaylistDao(this);
        initViews();
        bindService(new Intent(this, MusicService.class), serviceConn, Context.BIND_AUTO_CREATE);
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivMore = findViewById(R.id.iv_more);
        ivCover = findViewById(R.id.iv_cover);
        ivBgBlur = findViewById(R.id.iv_bg_blur);
        ivLike = findViewById(R.id.iv_like);
        ivAddPlaylist = findViewById(R.id.iv_add_to_playlist);
        ivDownload = findViewById(R.id.iv_download);
        ivMode = findViewById(R.id.iv_mode);
        ivPrevious = findViewById(R.id.iv_previous);
        ivPlayPause = findViewById(R.id.iv_play_pause);
        ivNext = findViewById(R.id.iv_next);
        ivPlaylist = findViewById(R.id.iv_playlist);
        tvTitle = findViewById(R.id.tv_title);
        tvArtist = findViewById(R.id.tv_artist);
        tvCurrentTime = findViewById(R.id.tv_current_time);
        tvTotalTime = findViewById(R.id.tv_total_time);
        seekBar = findViewById(R.id.seek_bar);
        llPlayPause = findViewById(R.id.ll_play_pause);

        ivBack.setOnClickListener(v -> finish());
        llPlayPause.setOnClickListener(v -> {
            if (musicService != null) musicService.togglePlay();
        });
        ivPrevious.setOnClickListener(v -> {
            if (musicService != null) musicService.previous();
        });
        ivNext.setOnClickListener(v -> {
            if (musicService != null) musicService.next();
        });
        ivMode.setOnClickListener(v -> switchPlayMode());
        ivLike.setOnClickListener(v -> toggleLike());
        ivAddPlaylist.setOnClickListener(v -> addToPlaylist());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (fromUser && musicService != null) {
                    int duration = musicService.getDuration();
                    if (duration > 0) {
                        musicService.seekTo((int) ((long) progress * duration / 1000));
                    }
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
            }
        });
    }

    private void updateUI(Music music, boolean isPlaying) {
        currentMusic = music;
        if (music == null) return;
        tvTitle.setText(music.getTitle() == null ? "未知歌曲" : music.getTitle());
        tvArtist.setText((music.getArtist() == null || music.getArtist().isEmpty()) ? "未知歌手" : music.getArtist());
        String cover = (music.getCoverUrl() != null && !music.getCoverUrl().isEmpty())
                ? music.getCoverUrl()
                : music.getCoverPath();
        if (cover != null && !cover.isEmpty()) {
            Glide.with(this).load(cover).placeholder(R.drawable.bg_oval_primary).error(R.drawable.bg_oval_primary).into(ivCover);
            Glide.with(this).load(cover)
                    .transform(new GlideBlurTransformation(25, 4)).placeholder(R.drawable.bg_oval_primary).error(R.drawable.bg_oval_primary).into(ivBgBlur);
        } else {
            ivCover.setImageResource(R.drawable.bg_oval_primary);
            ivBgBlur.setImageResource(R.drawable.bg_oval_primary);
        }
        ivPlayPause.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        int duration = musicService != null ? musicService.getDuration() : 0;
        tvTotalTime.setText(formatTime(duration));
        updateLikeState();
        updatePlayModeIcon();
    }

    private void updatePlayModeIcon() {
        if (musicService == null) return;
        int mode = musicService.getPlayMode();
        switch (mode) {
            case MusicService.MODE_SINGLE_LOOP:
                ivMode.setImageResource(R.drawable.ic_mode_single);
                break;
            case MusicService.MODE_RANDOM:
                ivMode.setImageResource(R.drawable.ic_mode_random);
                break;
            default:
                ivMode.setImageResource(R.drawable.ic_mode_list);
        }
    }

    private void switchPlayMode() {
        if (musicService == null) return;
        int mode = (musicService.getPlayMode() + 1) % 3;
        musicService.setPlayMode(mode);
        updatePlayModeIcon();
        String msg;
        switch (mode) {
            case MusicService.MODE_SINGLE_LOOP: msg = "单曲循环"; break;
            case MusicService.MODE_RANDOM: msg = "随机播放"; break;
            default: msg = "列表循环";
        }
        toast(msg);
    }

    private void updateLikeState() {
        if (currentMusic == null || currentMusic.getId() <= 0) return;
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        boolean liked = fav != null && playlistDao.isMusicInPlaylist(fav.getId(), currentMusic.getId());
        ivLike.setImageResource(liked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
    }

    private void toggleLike() {
        if (currentMusic == null || currentMusic.getId() <= 0) return;
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav == null) return;
        boolean liked = playlistDao.isMusicInPlaylist(fav.getId(), currentMusic.getId());
        if (liked) {
            playlistDao.removeMusic(fav.getId(), currentMusic.getId());
            toast("已取消喜欢");
        } else {
            playlistDao.addMusic(fav.getId(), currentMusic.getId());
            toast("已添加到我喜欢");
        }
        updateLikeState();
    }

    private void addToPlaylist() {
        if (currentMusic == null) return;
        Intent intent = new Intent(this, AddToPlaylistActivity.class);
        intent.putExtra(AddToPlaylistActivity.EXTRA_MUSIC_ID, currentMusic.getId());
        startActivity(intent);
    }

    private String formatTime(int ms) {
        if (ms <= 0) return "00:00";
        int total = ms / 1000;
        int m = total / 60;
        int s = total % 60;
        return String.format("%02d:%02d", m, s);
    }

    @Override
    public void onProgress(int current, int total) {
        tvCurrentTime.setText(formatTime(current));
        tvTotalTime.setText(formatTime(total));
        if (total > 0) {
            seekBar.setProgress((int) ((long) current * 1000 / total));
        }
    }

    @Override
    public void onPlayStateChanged(boolean isPlaying, Music music) {
        updateUI(music, isPlaying);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (serviceBound) {
            try {
                if (musicService != null) {
                    musicService.setProgressListener(null);
                    musicService.setPlayStateListener(null);
                }
                unbindService(serviceConn);
            } catch (Exception ignored) {
            }
            serviceBound = false;
        }
    }
}
