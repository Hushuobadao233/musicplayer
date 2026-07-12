package com.example.musicplayer;

import android.app.AlertDialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.musicplayer.adapter.PlaylistAdapter;
import com.example.musicplayer.db.MusicDao;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;

import java.util.List;

public class AddToPlaylistActivity extends BaseActivity {

    public static final String EXTRA_MUSIC_ID = "extra_music_id";

    private ImageView ivBack;
    private View llNewPlaylist;
    private RecyclerView rv;
    private TextView tvEmpty;
    private PlaylistDao playlistDao;
    private MusicDao musicDao;
    private PlaylistAdapter adapter;
    private long userId;
    private long musicId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_to_playlist);
        userId = prefs.getCurrentUserId();
        musicId = getIntent().getLongExtra(EXTRA_MUSIC_ID, -1);
        playlistDao = new PlaylistDao(this);
        musicDao = new MusicDao(this);
        initViews();
        refresh();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        llNewPlaylist = findViewById(R.id.ll_new_playlist);
        rv = findViewById(R.id.rv_playlists);
        tvEmpty = findViewById(R.id.tv_empty);

        ivBack.setOnClickListener(v -> finish());
        llNewPlaylist.setOnClickListener(v -> showCreateDialog());

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlaylistAdapter(this);
        rv.setAdapter(adapter);
        adapter.setOnItemClickListener((position, playlist) -> {
            if (musicId <= 0) return;
            boolean added = playlistDao.addMusic(playlist.getId(), musicId);
            toast(added ? "已添加到「" + playlist.getName() + "」" : "已在收藏夹中");
            finish();
        });
    }

    private void refresh() {
        List<Playlist> list = playlistDao.findByUser(userId);
        adapter.setList(list);
        if (list == null || list.isEmpty()) {
            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
        }
    }

    private void showCreateDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_input, null);
        EditText et = view.findViewById(R.id.et_input);
        et.setHint(R.string.playlist_name);
        new AlertDialog.Builder(this)
                .setTitle(R.string.create_playlist)
                .setView(view)
                .setPositiveButton("创建并添加", (dialog, which) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("请输入收藏夹名称");
                        return;
                    }
                    Playlist p = new Playlist();
                    p.setName(name);
                    long newId = playlistDao.create(p, userId);
                    if (newId > 0 && musicId > 0) {
                        playlistDao.addMusic(newId, musicId);
                        toast("已创建并添加到「" + name + "」");
                    }
                    finish();
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
