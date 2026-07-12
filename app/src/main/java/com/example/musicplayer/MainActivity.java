package com.example.musicplayer;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Build;
import android.os.Bundle;
import android.os.IBinder;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.fragment.DiscoverFragment;
import com.example.musicplayer.fragment.FavoriteFragment;
import com.example.musicplayer.fragment.HomeFragment;
import com.example.musicplayer.fragment.LocalMusicFragment;
import com.example.musicplayer.fragment.ProfileFragment;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;
import com.example.musicplayer.ui.BaseFragment;

import androidx.fragment.app.Fragment;
import androidx.fragment.app.FragmentManager;
import androidx.fragment.app.FragmentTransaction;

public class MainActivity extends BaseActivity implements MusicService.OnPlayStateListener {

    private LinearLayout navHome, navDiscover, navLocal, navFavorite, navProfile;
    private ImageView ivNavHome, ivNavDiscover, ivNavLocal, ivNavFavorite, ivNavProfile;
    private View[] navViews;
    private ImageView[] navIcons;

    private HomeFragment homeFragment;
    private DiscoverFragment discoverFragment;
    private LocalMusicFragment localFragment;
    private FavoriteFragment favoriteFragment;
    private ProfileFragment profileFragment;
    private BaseFragment currentFragment;

    private LinearLayout llPlayerBar;
    private ImageView ivCoverBar, ivPlayPauseBar, ivNextBar;
    private TextView tvTitleBar, tvArtistBar;

    private MusicService musicService;
    private boolean serviceBound = false;
    private PlaylistDao playlistDao;
    private long userId;

    private final ServiceConnection serviceConn = new ServiceConnection() {
        @Override
        public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            serviceBound = true;
            musicService.setPlayStateListener(MainActivity.this);
            if (localFragment != null) localFragment.setMusicService(musicService);
            if (favoriteFragment != null) favoriteFragment.setMusicService(musicService);
            Music current = musicService.getCurrentMusic();
            if (current != null) updatePlayerBar(current, musicService.isPlaying() || musicService.isPreparing());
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
        setContentView(R.layout.activity_main);
        userId = prefs.getCurrentUserId();
        playlistDao = new PlaylistDao(this);
        playlistDao.createFavoriteIfNotExists(userId);
        initViews();
        setupFragments();
        initMusicService();
    }

    private void initViews() {
        navHome = findViewById(R.id.nav_home);
        navDiscover = findViewById(R.id.nav_discover);
        navLocal = findViewById(R.id.nav_local);
        navFavorite = findViewById(R.id.nav_favorite);
        navProfile = findViewById(R.id.nav_profile);
        ivNavHome = findViewById(R.id.iv_nav_home);
        ivNavDiscover = findViewById(R.id.iv_nav_discover);
        ivNavLocal = findViewById(R.id.iv_nav_local);
        ivNavFavorite = findViewById(R.id.iv_nav_favorite);
        ivNavProfile = findViewById(R.id.iv_nav_profile);

        navViews = new View[]{navHome, navDiscover, navLocal, navFavorite, navProfile};
        navIcons = new ImageView[]{ivNavHome, ivNavDiscover, ivNavLocal, ivNavFavorite, ivNavProfile};

        navHome.setOnClickListener(v -> switchTab(0));
        navDiscover.setOnClickListener(v -> switchTab(1));
        navLocal.setOnClickListener(v -> switchTab(2));
        navFavorite.setOnClickListener(v -> switchTab(3));
        navProfile.setOnClickListener(v -> switchTab(4));

        llPlayerBar = findViewById(R.id.ll_player_bar);
        ivCoverBar = findViewById(R.id.iv_cover_bar);
        ivPlayPauseBar = findViewById(R.id.iv_play_pause_bar);
        ivNextBar = findViewById(R.id.iv_next_bar);
        tvTitleBar = findViewById(R.id.tv_title_bar);
        tvArtistBar = findViewById(R.id.tv_artist_bar);

        llPlayerBar.setOnClickListener(v -> {
            if (musicService != null && musicService.getCurrentMusic() != null) {
                startActivity(new Intent(this, PlayerActivity.class));
            }
        });
        ivPlayPauseBar.setOnClickListener(v -> {
            if (musicService != null) musicService.togglePlay();
        });
        ivNextBar.setOnClickListener(v -> {
            if (musicService != null) musicService.next();
        });
    }

    private void setupFragments() {
        FragmentManager fm = getSupportFragmentManager();
        homeFragment = new HomeFragment();
        discoverFragment = new DiscoverFragment();
        localFragment = new LocalMusicFragment();
        favoriteFragment = new FavoriteFragment();
        profileFragment = new ProfileFragment();
        fm.beginTransaction()
                .add(R.id.fl_content, homeFragment, "home")
                .add(R.id.fl_content, discoverFragment, "discover").hide(discoverFragment)
                .add(R.id.fl_content, localFragment, "local").hide(localFragment)
                .add(R.id.fl_content, favoriteFragment, "favorite").hide(favoriteFragment)
                .add(R.id.fl_content, profileFragment, "profile").hide(profileFragment)
                .commit();
        currentFragment = homeFragment;
        updateNavSelection(0);
    }

    private void switchTab(int index) {
        Fragment target;
        switch (index) {
            case 0: target = homeFragment; break;
            case 1: target = discoverFragment; break;
            case 2: target = localFragment; break;
            case 3: target = favoriteFragment; break;
            case 4: target = profileFragment; break;
            default: target = homeFragment;
        }
        if (target == currentFragment) return;
        FragmentTransaction ft = getSupportFragmentManager().beginTransaction();
        ft.hide(currentFragment).show(target).commit();
        currentFragment = (BaseFragment) target;
        updateNavSelection(index);
    }

    private void updateNavSelection(int selected) {
        int[] activeColors = {R.color.primary, R.color.primary, R.color.primary, R.color.like_red, R.color.primary};
        int[] normalIcons = {
                R.drawable.ic_home, R.drawable.ic_discover, R.drawable.ic_download,
                R.drawable.ic_favorite_border, R.drawable.ic_profile
        };
        int[] activeIcons = {
                R.drawable.ic_home, R.drawable.ic_discover, R.drawable.ic_download,
                R.drawable.ic_favorite, R.drawable.ic_profile
        };
        for (int i = 0; i < navIcons.length; i++) {
            boolean isActive = i == selected;
            if (isActive && i == 3) {
                navIcons[i].setImageResource(activeIcons[i]);
                navIcons[i].setColorFilter(getResources().getColor(activeColors[i]));
            } else {
                navIcons[i].setImageResource(normalIcons[i]);
                navIcons[i].setColorFilter(getResources().getColor(isActive ? activeColors[i] : R.color.text_secondary));
            }
        }
    }

    private void initMusicService() {
        Intent intent = new Intent(this, MusicService.class);
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent);
        } else {
            startService(intent);
        }
        bindService(intent, serviceConn, Context.BIND_AUTO_CREATE);
    }

    @Override
    public void onPlayStateChanged(boolean isPlaying, Music music) {
        updatePlayerBar(music, isPlaying);
    }

    private void updatePlayerBar(Music music, boolean isPlaying) {
        if (music == null) {
            llPlayerBar.setVisibility(View.GONE);
            return;
        }
        llPlayerBar.setVisibility(View.VISIBLE);
        tvTitleBar.setText(music.getTitle() == null ? "未知歌曲" : music.getTitle());
        String artist = (music.getArtist() == null || music.getArtist().isEmpty()) ? "未知歌手" : music.getArtist();
        tvArtistBar.setText(artist);
        String cover = (music.getCoverUrl() != null && !music.getCoverUrl().isEmpty())
                ? music.getCoverUrl()
                : music.getCoverPath();
        if (cover != null && !cover.isEmpty()) {
            Glide.with(this).load(cover).placeholder(R.drawable.bg_card_16dp).error(R.drawable.bg_card_16dp).into(ivCoverBar);
        } else {
            ivCoverBar.setImageResource(R.drawable.bg_card_16dp);
        }
        ivPlayPauseBar.setImageResource(isPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (serviceBound) {
            try {
                if (musicService != null) musicService.setPlayStateListener(null);
                unbindService(serviceConn);
            } catch (Exception ignored) {
            }
            serviceBound = false;
        }
    }
}
