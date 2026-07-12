package com.example.musicplayer;

import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.musicplayer.adapter.PlaylistAdapter;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseActivity;

import java.util.List;

public class PlaylistManagerActivity extends BaseActivity {

    private ImageView ivBack;
    private View llAdd;
    private RecyclerView rv;
    private TextView tvEmpty;
    private PlaylistDao playlistDao;
    private PlaylistAdapter adapter;
    private long userId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_playlist_manager);
        userId = prefs.getCurrentUserId();
        playlistDao = new PlaylistDao(this);
        initViews();
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        refresh();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        llAdd = findViewById(R.id.ll_add);
        rv = findViewById(R.id.rv_playlists);
        tvEmpty = findViewById(R.id.tv_empty);

        ivBack.setOnClickListener(v -> finish());
        llAdd.setOnClickListener(v -> showCreateDialog());

        rv.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PlaylistAdapter(this);
        rv.setAdapter(adapter);
        adapter.setOnItemClickListener((position, playlist) -> {
            Intent intent = new Intent(this, PlaylistDetailActivity.class);
            intent.putExtra(PlaylistDetailActivity.EXTRA_PLAYLIST_ID, playlist.getId());
            startActivity(intent);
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
                .setPositiveButton("创建", (dialog, which) -> {
                    String name = et.getText().toString().trim();
                    if (name.isEmpty()) {
                        toast("请输入收藏夹名称");
                        return;
                    }
                    Playlist p = new Playlist();
                    p.setName(name);
                    playlistDao.create(p, userId);
                    refresh();
                    toast("收藏夹创建成功");
                })
                .setNegativeButton("取消", null)
                .show();
    }
}
