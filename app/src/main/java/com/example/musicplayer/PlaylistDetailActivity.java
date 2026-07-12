package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.musicplayer.adapter.MusicAdapter;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;

import java.util.ArrayList;
import java.util.List;

public class PlaylistDetailActivity extends BaseActivity {

    public static final String EXTRA_PLAYLIST_ID = "extra_playlist_id";

    private ImageView ivBack, ivCover;
    private TextView tvTitle, tvCount, tvEmpty;
    private LinearLayout llPlayAll;
    private RecyclerView rv;
    private MusicAdapter adapter;
    private PlaylistDao playlistDao;
    private long playlistId;
    private Playlist playlist;
    private List<Music> musicList = new ArrayList<>();
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist_detail);
        playlistId = getIntent().getLongExtra(EXTRA_PLAYLIST_ID, -1);
        userId = prefs.getCurrentUserId();
        playlistDao = new PlaylistDao(this);
        initViews();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        ivCover = findViewById(R.id.iv_cover);
        tvTitle = findViewById(R.id.tv_title);
        tvCount = findViewById(R.id.tv_count);
        tvEmpty = findViewById(R.id.tv_empty);
        llPlayAll = findViewById(R.id.ll_play_all);
        rv = findViewById(R.id.rv_musics);

        ivBack.setOnClickListener(v -> finish());
        llPlayAll.setOnClickListener(v -> {
            if (!musicList.isEmpty()) {
                Intent intent = new Intent(this, MusicService.class);
                startService(intent);
                toast("播放收藏夹全部音乐");
            }
        });

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new MusicAdapter(this);
        rv.setAdapter(adapter);
        adapter.setOnItemClickListener((position, music) -> {
            Intent intent = new Intent(this, MusicService.class);
            startService(intent);
            toast("开始播放：" + music.getTitle());
        });
        adapter.setOnLikeToggleListener((position, music, newLikeState) -> {
            if (!playlist.isFavoritePlaylist()) return;
            Playlist fav = playlistDao.findFavoritePlaylist(userId);
            if (fav == null) return;
            if (!newLikeState) {
                playlistDao.removeMusic(fav.getId(), music.getId());
                musicList.remove(position);
                adapter.notifyItemRemoved(position);
                adapter.notifyItemRangeChanged(position, musicList.size());
                tvCount.setText(musicList.size() + " 首");
                toast("已移除");
                if (musicList.isEmpty()) tvEmpty.setVisibility(View.VISIBLE);
            }
        });
    }

    private void refresh() {
        if (playlistId <= 0) {
            finish();
            return;
        }
        playlist = playlistDao.findById(playlistId);
        if (playlist == null) {
            finish();
            return;
        }
        tvTitle.setText(playlist.getName());
        if (playlist.isFavoritePlaylist()) {
            ivCover.setImageResource(R.drawable.ic_favorite);
        } else {
            ivCover.setImageResource(R.drawable.ic_playlist);
        }
        musicList = playlistDao.getMusicsInPlaylist(playlistId);
        tvCount.setText((musicList == null ? 0 : musicList.size()) + " 首");
        adapter.setList(musicList);
        if (musicList == null || musicList.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
        }
    }
}
