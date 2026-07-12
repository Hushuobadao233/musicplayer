package com.example.musicplayer.fragment;

import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;

import com.example.musicplayer.PlaylistManagerActivity;
import com.example.musicplayer.R;
import com.example.musicplayer.SearchActivity;
import com.example.musicplayer.ui.BaseFragment;

public class DiscoverFragment extends BaseFragment {

    private ImageView ivBg;
    private LinearLayout llSearch;
    private LinearLayout llSearchNetease, llHotList, llNewSongs, llPlaylists;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_discover;
    }

    @Override
    protected void initViews(View view) {
        ivBg = view.findViewById(R.id.iv_bg);
        llSearch = view.findViewById(R.id.ll_search);
        llSearchNetease = view.findViewById(R.id.ll_bilibili);
        llHotList = view.findViewById(R.id.ll_hot);
        llNewSongs = view.findViewById(R.id.ll_new);
        llPlaylists = view.findViewById(R.id.ll_playlists);
        applyBackground(ivBg);

        View.OnClickListener searchListener = v -> {
            Intent intent = new Intent(requireContext(), SearchActivity.class);
            if (v == llSearchNetease) {
                intent.putExtra(SearchActivity.EXTRA_DEFAULT_SOURCE, SearchActivity.SOURCE_NETEASE);
            }
            startActivity(intent);
        };
        llSearch.setOnClickListener(searchListener);
        llSearchNetease.setOnClickListener(searchListener);
        llHotList.setOnClickListener(searchListener);
        llNewSongs.setOnClickListener(searchListener);

        llPlaylists.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), PlaylistManagerActivity.class));
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        applyBackground(ivBg);
    }
}
