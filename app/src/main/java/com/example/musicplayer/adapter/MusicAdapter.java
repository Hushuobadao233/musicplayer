package com.example.musicplayer.adapter;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.R;
import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;
import com.example.musicplayer.util.PrefsManager;

import java.util.ArrayList;
import java.util.List;

public class MusicAdapter extends RecyclerView.Adapter<MusicAdapter.MusicViewHolder> {

    private final Context context;
    private List<Music> list = new ArrayList<>();
    private OnItemClickListener itemClickListener;
    private OnMoreClickListener moreClickListener;
    private long currentUserId = -1;
    private PlaylistDao playlistDao;

    public interface OnItemClickListener {
        void onItemClick(int position, Music music);
    }

    public interface OnMoreClickListener {
        void onMoreClick(int position, Music music, View anchorView);
    }

    public MusicAdapter(Context context) {
        this.context = context;
        currentUserId = PrefsManager.getInstance(context).getCurrentUserId();
        playlistDao = new PlaylistDao(context);
    }

    public void setList(List<Music> data) {
        this.list = data != null ? data : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    public void setOnMoreClickListener(OnMoreClickListener listener) {
        this.moreClickListener = listener;
    }

    @NonNull
    @Override
    public MusicViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_music, parent, false);
        return new MusicViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull MusicViewHolder holder, int position) {
        Music music = list.get(position);
        holder.tvTitle.setText(music.getTitle() == null ? "未知歌曲" : music.getTitle());
        String artist = (music.getArtist() == null || music.getArtist().isEmpty()) ? "未知歌手" : music.getArtist();
        String album = (music.getAlbum() == null || music.getAlbum().isEmpty()) ? "" : " - " + music.getAlbum();
        holder.tvArtist.setText(artist + album + "  " + music.getDurationString());

        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) {
                itemClickListener.onItemClick(position, music);
            }
        });

        holder.ivMore.setOnClickListener(v -> {
            if (moreClickListener != null) {
                moreClickListener.onMoreClick(position, music, v);
            }
        });

        boolean isLiked = false;
        if (currentUserId > 0 && music.getId() > 0) {
            Playlist fav = playlistDao.findFavoritePlaylist(currentUserId);
            if (fav != null) {
                isLiked = playlistDao.isMusicInPlaylist(fav.getId(), music.getId());
            }
        }
        holder.ivLike.setImageResource(isLiked ? R.drawable.ic_favorite : R.drawable.ic_favorite_border);
        final boolean finalIsLiked = isLiked;
        holder.ivLike.setOnClickListener(v -> {
            if (onLikeToggleListener != null) {
                onLikeToggleListener.onLikeToggle(position, music, !finalIsLiked);
            }
        });

        if (music.getSourceType() == Music.SOURCE_LOCAL) {
            holder.ivSource.setVisibility(View.VISIBLE);
            holder.ivSource.setImageResource(R.drawable.ic_download);
        } else if (music.getSourceType() == Music.SOURCE_DOWNLOADED) {
            holder.ivSource.setVisibility(View.VISIBLE);
            holder.ivSource.setImageResource(R.drawable.ic_download);
        } else {
            holder.ivSource.setVisibility(View.GONE);
        }
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    public interface OnLikeToggleListener {
        void onLikeToggle(int position, Music music, boolean newLikeState);
    }

    private OnLikeToggleListener onLikeToggleListener;

    public void setOnLikeToggleListener(OnLikeToggleListener listener) {
        this.onLikeToggleListener = listener;
    }

    static class MusicViewHolder extends RecyclerView.ViewHolder {
        TextView tvTitle;
        TextView tvArtist;
        ImageView ivMore;
        ImageView ivLike;
        ImageView ivSource;

        MusicViewHolder(View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.tv_title);
            tvArtist = itemView.findViewById(R.id.tv_artist);
            ivMore = itemView.findViewById(R.id.iv_more);
            ivLike = itemView.findViewById(R.id.iv_like);
            ivSource = itemView.findViewById(R.id.iv_source);
        }
    }
}
