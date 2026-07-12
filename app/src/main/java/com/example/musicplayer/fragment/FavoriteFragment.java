package com.example.musicplayer.fragment;

import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import androidx.swiperefreshlayout.widget.SwipeRefreshLayout;

import com.example.musicplayer.MusicService;
import com.example.musicplayer.R;
import com.example.musicplayer.adapter.MusicAdapter;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.ui.BaseFragment;

import java.util.ArrayList;
import java.util.List;

public class FavoriteFragment extends BaseFragment {

    private ImageView ivBg;
    private RecyclerView rv;
    private TextView tvEmpty;
    private SwipeRefreshLayout srl;
    private MusicAdapter adapter;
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
        tvTitle.setText(R.string.my_favorites);
        applyBackground(ivBg);

        userId = prefs.getCurrentUserId();
        playlistDao = new PlaylistDao(requireContext());

        rv.setLayoutManager(new LinearLayoutManager(requireContext()));
        adapter = new MusicAdapter(requireContext());
        rv.setAdapter(adapter);

        adapter.setOnItemClickListener((position, music) -> {
            if (musicService != null) {
                musicService.setPlayList(currentList, position);
            }
        });
        adapter.setOnLikeToggleListener((position, music, newLikeState) -> toggleLike(position, music, newLikeState));

        srl.setOnRefreshListener(this::refreshData);
        srl.setColorSchemeResources(R.color.primary);

        refreshData();
    }

    public void setMusicService(MusicService service) {
        this.musicService = service;
    }

    private void refreshData() {
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav == null) {
            currentList = new ArrayList<>();
        } else {
            currentList = playlistDao.getMusicsInPlaylist(fav.getId());
        }
        if (currentList == null) currentList = new ArrayList<>();
        adapter.setList(currentList);
        srl.setRefreshing(false);
        if (currentList.isEmpty()) {
            tvEmpty.setText("还没有喜欢的音乐\n去发现页搜索好歌吧");
            tvEmpty.setVisibility(View.VISIBLE);
            rv.setVisibility(View.GONE);
        } else {
            tvEmpty.setVisibility(View.GONE);
            rv.setVisibility(View.VISIBLE);
        }
    }

    private void toggleLike(int position, Music music, boolean like) {
        Playlist fav = playlistDao.findFavoritePlaylist(userId);
        if (fav == null) return;
        if (!like) {
            playlistDao.removeMusic(fav.getId(), music.getId());
            currentList.remove(position);
            adapter.notifyItemRemoved(position);
            adapter.notifyItemRangeChanged(position, currentList.size());
            if (currentList.isEmpty()) {
                tvEmpty.setText("还没有喜欢的音乐\n去发现页搜索好歌吧");
                tvEmpty.setVisibility(View.VISIBLE);
                rv.setVisibility(View.GONE);
            }
            toast("已从我喜欢移除");
        }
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
        refreshData();
    }
}
