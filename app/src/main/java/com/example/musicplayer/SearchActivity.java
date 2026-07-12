package com.example.musicplayer;

import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.ServiceConnection;
import android.os.Bundle;
import android.os.IBinder;
import android.text.Editable;
import android.text.TextUtils;
import android.text.TextWatcher;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.musicplayer.adapter.MusicAdapter;
import com.example.musicplayer.api.NeteaseApiClient;
import com.example.musicplayer.db.MusicDao;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class SearchActivity extends BaseActivity {

    public static final String EXTRA_DEFAULT_SOURCE = "extra_default_source";
    public static final int SOURCE_ALL = 0;
    public static final int SOURCE_NETEASE = 1;
    public static final int SOURCE_SONG = 2;
    public static final int SOURCE_ARTIST = 3;

    private ImageView ivBack, ivBg;
    private EditText etSearch;
    private TextView tvSearchAction;
    private TextView tvSourceAll, tvSourceBilibili, tvSourceSong, tvSourceArtist;
    private RecyclerView rvResults;
    private LinearLayout llHint;
    private TextView tvEmpty;

    private MusicAdapter adapter;
    private MusicDao musicDao;
    private PlaylistDao playlistDao;
    private long userId;
    private int currentSource = SOURCE_ALL;
    private String lastKeyword = "";
    private volatile boolean isSearching = false;
    private long lastSearchStartMs = 0L;
    private String lastSearchKeyword = "";

    private MusicService musicService;
    private boolean isBound = false;
    private final ServiceConnection serviceConn = new ServiceConnection() {
        @Override public void onServiceConnected(ComponentName name, IBinder service) {
            MusicService.MusicBinder binder = (MusicService.MusicBinder) service;
            musicService = binder.getService();
            isBound = true;
        }
        @Override public void onServiceDisconnected(ComponentName name) {
            musicService = null;
            isBound = false;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_search);
        userId = prefs.getCurrentUserId();
        musicDao = new MusicDao(this);
        playlistDao = new PlaylistDao(this);
        initViews();
        Intent intent = new Intent(this, MusicService.class);
        startService(intent);
        bindService(intent, serviceConn, Context.BIND_AUTO_CREATE);
        int defaultSource = getIntent().getIntExtra(EXTRA_DEFAULT_SOURCE, SOURCE_ALL);
        selectSource(defaultSource);
        applyBackground(ivBg);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (isBound) {
            try { unbindService(serviceConn); } catch (Exception ignored) {}
            isBound = false;
            musicService = null;
        }
    }

    private void applyBackground(ImageView bg) {
        if (bg == null) return;
        com.example.musicplayer.model.AppSettings settings = prefs.getAppSettings();
        if (settings.hasCustomBackground()) {
            bg.setVisibility(View.VISIBLE);
            ImageView.ScaleType scaleType;
            switch (settings.getScaleType()) {
                case com.example.musicplayer.model.AppSettings.SCALE_FIT_CENTER:
                    scaleType = ImageView.ScaleType.FIT_CENTER; break;
                case com.example.musicplayer.model.AppSettings.SCALE_FIT_XY:
                    scaleType = ImageView.ScaleType.FIT_XY; break;
                default: scaleType = ImageView.ScaleType.CENTER_CROP;
            }
            bg.setScaleType(scaleType);
            if (settings.isBlurEnabled()) {
                com.bumptech.glide.Glide.with(this).load(settings.getBackgroundImagePath())
                        .transform(new com.example.musicplayer.util.GlideBlurTransformation(settings.getBlurRadius(), 4))
                        .into(bg);
            } else {
                com.bumptech.glide.Glide.with(this).load(settings.getBackgroundImagePath()).into(bg);
            }
        } else {
            bg.setVisibility(View.GONE);
        }
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivBg = findViewById(R.id.iv_bg);
        etSearch = findViewById(R.id.et_search);
        tvSearchAction = findViewById(R.id.tv_search_action);
        tvSourceAll = findViewById(R.id.tv_source_all);
        tvSourceBilibili = findViewById(R.id.tv_source_bilibili);
        tvSourceSong = findViewById(R.id.tv_source_song);
        tvSourceArtist = findViewById(R.id.tv_source_artist);
        rvResults = findViewById(R.id.rv_results);
        llHint = findViewById(R.id.ll_hint);
        tvEmpty = findViewById(R.id.tv_empty);

        ivBack.setOnClickListener(v -> finish());
        tvSearchAction.setOnClickListener(v -> doSearch());

        tvSourceAll.setOnClickListener(v -> selectSource(SOURCE_ALL));
        tvSourceBilibili.setOnClickListener(v -> selectSource(SOURCE_NETEASE));
        tvSourceSong.setOnClickListener(v -> selectSource(SOURCE_SONG));
        tvSourceArtist.setOnClickListener(v -> selectSource(SOURCE_ARTIST));

        rvResults.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MusicAdapter(this);
        rvResults.setAdapter(adapter);

        adapter.setOnItemClickListener((position, music) -> playMusicOnline(music));
        adapter.setOnLikeToggleListener((position, music, newLikeState) -> toggleLike(music, newLikeState));

        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH
                    || (event != null && event.getKeyCode() == KeyEvent.KEYCODE_ENTER && event.getAction() == KeyEvent.ACTION_DOWN)) {
                doSearch();
                return true;
            }
            return false;
        });
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) {}
            @Override public void afterTextChanged(Editable s) {
                if (TextUtils.isEmpty(s.toString().trim())) {
                    lastKeyword = "";
                    llHint.setVisibility(View.VISIBLE);
                    tvEmpty.setVisibility(View.GONE);
                    rvResults.setVisibility(View.GONE);
                }
            }
        });
    }

    private void selectSource(int source) {
        currentSource = source;
        TextView[] tabs = {tvSourceAll, tvSourceBilibili, tvSourceSong, tvSourceArtist};
        for (int i = 0; i < tabs.length; i++) {
            if (i == source) {
                tabs[i].setBackgroundResource(R.drawable.bg_oval_primary);
                tabs[i].setTextColor(getResources().getColor(R.color.white));
            } else {
                tabs[i].setBackgroundResource(R.drawable.bg_button_secondary);
                tabs[i].setTextColor(getResources().getColor(R.color.text_primary));
            }
        }
        if (!TextUtils.isEmpty(lastKeyword)) {
            doSearch();
        }
    }

    private void doSearch() {
        String keyword = etSearch.getText().toString().trim();
        if (TextUtils.isEmpty(keyword)) {
            toast("请输入关键词");
            return;
        }
        lastKeyword = keyword;
        llHint.setVisibility(View.GONE);
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
        performSearch(keyword);
    }

    private void performSearch(final String keyword) {
        if (TextUtils.isEmpty(keyword)) return;
        long now = System.currentTimeMillis();
        // 防重复：同一关键词 1 秒内忽略重复点击
        if (isSearching
                || (keyword.equals(lastSearchKeyword) && (now - lastSearchStartMs) < 1200L)) {
            return;
        }
        isSearching = true;
        lastSearchStartMs = now;
        lastSearchKeyword = keyword;
        tvEmpty.setVisibility(View.VISIBLE);
        rvResults.setVisibility(View.GONE);
        tvEmpty.setText("正在从网易云官方搜索「" + keyword + "」…\n（若国内节点不通，将 8 秒内自动切换到 FizzMusic 兜底）");

        new Thread(() -> {
            final List<Music> localMatches = new ArrayList<>();
            try {
                localMatches.addAll(musicDao.searchByKeyword(userId, keyword));
            } catch (Exception ignored) {}

            final List<Music> filteredLocal = new ArrayList<>();
            if (currentSource == SOURCE_ARTIST) {
                for (Music m : localMatches) {
                    if (m.getArtist() != null && m.getArtist().toLowerCase().contains(keyword.toLowerCase())) {
                        filteredLocal.add(m);
                    }
                }
            } else if (currentSource == SOURCE_SONG) {
                for (Music m : localMatches) {
                    if (m.getTitle() != null && m.getTitle().toLowerCase().contains(keyword.toLowerCase())) {
                        filteredLocal.add(m);
                    }
                }
            } else {
                filteredLocal.addAll(localMatches);
            }

            final boolean needOnline = (currentSource == SOURCE_ALL || currentSource == SOURCE_NETEASE);
            runOnUiThread(() -> {
                if (!needOnline) {
                    sortBySimilarity(filteredLocal, keyword);
                    adapter.setList(filteredLocal);
                    updateEmptyView(filteredLocal.isEmpty(), null);
                    isSearching = false;
                    return;
                }
                NeteaseApiClient.search(keyword, 30, new NeteaseApiClient.OnSearchListener() {
                    @Override public void onSuccess(List<Music> neteaseList) {
                        List<Music> merged = new ArrayList<>(filteredLocal);
                        merged.addAll(neteaseList);
                        sortBySimilarity(merged, keyword);
                        adapter.setList(merged);
                        updateEmptyView(merged.isEmpty(), null);
                        isSearching = false;
                    }
                    @Override public void onError(String msg) {
                        sortBySimilarity(filteredLocal, keyword);
                        adapter.setList(filteredLocal);
                        updateEmptyView(filteredLocal.isEmpty(), "联网搜索失败：\n" + msg);
                        isSearching = false;
                    }
                });
            });
        }).start();
    }

    private void updateEmptyView(boolean isEmpty, String errorMsg) {
        if (errorMsg != null) {
            tvEmpty.setText(errorMsg);
            tvEmpty.setVisibility(View.VISIBLE);
            rvResults.setVisibility(View.GONE);
            return;
        }
        if (isEmpty) {
            tvEmpty.setText("没有找到相关歌曲，换个关键词试试");
            tvEmpty.setVisibility(View.VISIBLE);
            rvResults.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rvResults.setVisibility(View.VISIBLE);
        }
    }

    private void playMusicOnline(final Music music) {
        if (music == null) return;
        if (music.getSourceType() == Music.SOURCE_LOCAL || music.getSourceType() == Music.SOURCE_DOWNLOADED) {
            if (musicService != null) musicService.playSingle(music);
            else toast("播放服务未就绪，请稍候再试");
            return;
        }
        if (!TextUtils.isEmpty(music.getDownloadUrl())) {
            if (musicService != null) {
                musicService.playSingle(music);
                toast("开始播放：" + music.getTitle());
            } else {
                toast("播放服务未就绪，请稍候再试");
            }
            return;
        }
        final String loadingToast = "正在获取播放地址…";
        toast(loadingToast);
        NeteaseApiClient.ensurePlayUrl(music, new NeteaseApiClient.OnPlayUrlListener() {
            @Override public void onSuccess(String url) {
                music.setDownloadUrl(url);
                if (musicService != null) {
                    musicService.playSingle(music);
                    toast("开始播放：" + music.getTitle());
                } else {
                    toast("播放服务未就绪，请稍候再试");
                }
            }
            @Override public void onError(String msg) {
                toast("播放失败：该歌曲为VIP或受版权限制，请换一首试试。详情：" + msg);
            }
        });
    }

    private void sortBySimilarity(List<Music> list, String keyword) {
        final String kw = keyword.toLowerCase();
        Collections.sort(list, new Comparator<Music>() {
            private int score(Music m) {
                int s = 0;
                String t = m.getTitle() != null ? m.getTitle().toLowerCase() : "";
                String a = m.getArtist() != null ? m.getArtist().toLowerCase() : "";
                if (t.equals(kw)) s += 1000;
                if (t.startsWith(kw)) s += 500;
                if (t.contains(kw)) s += 200;
                if (a.equals(kw)) s += 400;
                if (a.contains(kw)) s += 100;
                if (m.getSourceType() == Music.SOURCE_LOCAL || m.getSourceType() == Music.SOURCE_DOWNLOADED) s += 50;
                return s;
            }
            @Override public int compare(Music o1, Music o2) {
                return score(o2) - score(o1);
            }
        });
    }

    private void toggleLike(Music music, boolean like) {
        if (music.getId() <= 0) {
            long id = musicDao.insert(music, userId);
            music.setId(id);
        }
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav == null) return;
        if (like) {
            playlistDao.addMusic(fav.getId(), music.getId());
            toast("已添加到我喜欢");
        } else {
            playlistDao.removeMusic(fav.getId(), music.getId());
            toast("已取消喜欢");
        }
    }
}
