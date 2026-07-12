package com.example.musicplayer.fragment;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.musicplayer.MusicService;
import com.example.musicplayer.R;
import com.example.musicplayer.adapter.MusicAdapter;
import com.example.musicplayer.db.MusicDao;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseFragment;
import com.example.musicplayer.util.MusicScanner;
import com.example.musicplayer.util.PermissionUtils;

import java.util.ArrayList;
import java.util.List;

public class LocalMusicFragment extends BaseFragment {

    private ImageView ivBg;
    private RecyclerView rv;
    private TextView tvEmpty;
    private SwipeRefreshLayout srl;
    private MusicAdapter adapter;
    private MusicDao musicDao;
    private PlaylistDao playlistDao;
    private long userId;
    private List<Music> currentList = new ArrayList<>();
    private MusicService musicService;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_music_list;
    }

    @Override
    protected void initViews(View view) {
        ivBg = view.findViewById(R.id.iv_bg);
        rv = view.findViewById(R.id.rv);
        tvEmpty = view.findViewById(R.id.tv_empty);
        srl = view.findViewById(R.id.srl);
        TextView tvTitle = view.findViewById(R.id.tv_title);
        tvTitle.setText(R.string.local_download);
        applyBackground(ivBg);

        userId = prefs.getCurrentUserId();
        musicDao = new MusicDao(requireContext());
        playlistDao = new PlaylistDao(requireContext());

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MusicAdapter(requireContext());
        rv.setAdapter(adapter);

        adapter.setOnItemClickListener((position, music) -> {
            if (musicService != null) {
                musicService.setPlayList(currentList, position);
            }
        });
        adapter.setOnLikeToggleListener((position, music, newLikeState) -> toggleLike(music, newLikeState));

        srl.setOnRefreshListener(this::refreshData);
        srl.setColorSchemeResources(R.color.primary);

        checkPermissionAndLoad();
    }

    public void setMusicService(MusicService service) {
        this.musicService = service;
    }

    private void checkPermissionAndLoad() {
        if (PermissionUtils.hasStoragePermissions(requireContext())) {
            refreshData();
        } else {
            requestPermissions(PermissionUtils.getStoragePermissions(),
                    PermissionUtils.REQUEST_STORAGE_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PermissionUtils.REQUEST_STORAGE_PERMISSION) {
            if (PermissionUtils.isPermissionGranted(grantResults)) {
                refreshData();
            } else {
                tvEmpty.setText(R.string.permission_storage_denied);
                tvEmpty.setVisibility(View.VISIBLE);
                rv.setVisibility(View.GONE);
            }
        }
    }

    private void refreshData() {
        new Thread(() -> {
            List<Music> scanned = MusicScanner.scanLocalMusic(requireContext());
            for (Music m : scanned) {
                musicDao.insertOrUpdateLocal(m, userId);
            }
            List<Music> dbList = musicDao.findLocalOrDownloaded(userId);
            if (getActivity() != null) {
                requireActivity().runOnUiThread(() -> {
                    currentList = dbList != null ? dbList : new ArrayList<>();
                    adapter.setList(currentList);
                    srl.setRefreshing(false);
                    if (currentList.isEmpty()) {
                        tvEmpty.setText(R.string.no_music_found);
                        tvEmpty.setVisibility(View.VISIBLE);
                        rv.setVisibility(View.GONE);
                    } else {
                        tvEmpty.setVisibility(View.GONE);
                        rv.setVisibility(View.VISIBLE);
                    }
                });
            }
        }).start();
    }

    private void toggleLike(Music music, boolean like) {
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav == null) return;
        if (like) {
            playlistDao.addMusic(fav.getId(), music.getId());
            toast("已添加到我喜欢");
        } else {
            playlistDao.removeMusic(fav.getId(), music.getId());
            toast("已从我喜欢移除");
        }
        int idx = currentList.indexOf(music);
        if (idx >= 0) adapter.notifyItemChanged(idx);
    }

    private void toast(String msg) {
        if (getContext() != null) {
            android.widget.Toast.makeText(getContext(), msg, android.widget.Toast.LENGTH_SHORT).show();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        applyBackground(ivBg);
        if (PermissionUtils.hasStoragePermissions(requireContext())) {
            refreshData();
        }
    }
}
