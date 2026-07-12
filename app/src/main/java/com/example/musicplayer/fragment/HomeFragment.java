package com.example.musicplayer.fragment;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.musicplayer.R;
import com.example.musicplayer.SearchActivity;
import com.example.musicplayer.db.MusicDao;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.model.User;
import com.example.musicplayer.ui.BaseFragment;
import com.example.musicplayer.util.PrefsManager;

import java.util.List;

public class HomeFragment extends BaseFragment {

    private ImageView ivBg;
    private LinearLayout llSearch;
    private TextView tvHello, tvSubtitle, tvFavCount, tvLocalCount, tvDownloadCount;
    private MusicDao musicDao;
    private PlaylistDao playlistDao;
    private long userId;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_home;
    }

    @Override
    protected void initViews(View view) {
        ivBg = view.findViewById(R.id.iv_bg);
        llSearch = view.findViewById(R.id.ll_search);
        tvHello = view.findViewById(R.id.tv_hello);
        tvSubtitle = view.findViewById(R.id.tv_subtitle);
        tvFavCount = view.findViewById(R.id.tv_fav_count);
        tvLocalCount = view.findViewById(R.id.tv_local_count);
        tvDownloadCount = view.findViewById(R.id.tv_download_count);
        applyBackground(ivBg);

        userId = prefs.getCurrentUserId();
        musicDao = new MusicDao(requireContext());
        playlistDao = new PlaylistDao(requireContext());

        llSearch.setOnClickListener(v -> {
            Intent intent = new Intent(requireContext(), SearchActivity.class);
            startActivity(intent);
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        refreshUserInfo();
        refreshCounts();
        applyBackground(ivBg);
    }

    private void refreshUserInfo() {
        User user = new com.example.musicplayer.db.UserDao(requireContext()).findById(userId);
        if (user != null) {
            tvHello.setText("你好，" + user.getNickname());
        } else {
            tvHello.setText("你好");
        }
    }

    private void refreshCounts() {
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav != null) {
            tvFavCount.setText(String.valueOf(fav.getMusicCount()));
        } else {
            tvFavCount.setText("0");
        }
        List<Music> localList = musicDao.findByUserAndSource(userId, Music.SOURCE_LOCAL);
        tvLocalCount.setText(String.valueOf(localList.size()));
        List<Music> downloadList = musicDao.findByUserAndSource(userId, Music.SOURCE_DOWNLOADED);
        tvDownloadCount.setText(String.valueOf(downloadList.size()));
    }
}
