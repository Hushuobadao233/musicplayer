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
import com.example.musicplayer.model.Playlist;

import java.util.ArrayList;
import java.util.List;

public class PlaylistAdapter extends RecyclerView.Adapter<PlaylistAdapter.PlaylistViewHolder> {

    private final Context context;
    private List<Playlist> list = new ArrayList<>();
    private OnItemClickListener itemClickListener;

    public interface OnItemClickListener {
        void onItemClick(int position, Playlist playlist);
    }

    public PlaylistAdapter(Context context) {
        this.context = context;
    }

    public void setList(List<Playlist> data) {
        this.list = data != null ? data : new ArrayList<>();
        notifyDataSetChanged();
    }

    public void setOnItemClickListener(OnItemClickListener listener) {
        this.itemClickListener = listener;
    }

    @NonNull
    @Override
    public PlaylistViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_playlist, parent, false);
        return new PlaylistViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull PlaylistViewHolder holder, int position) {
        Playlist playlist = list.get(position);
        holder.tvName.setText(playlist.getName());
        holder.tvCount.setText(playlist.getMusicCount() + " 首");
        if (playlist.isFavoritePlaylist()) {
            holder.ivIcon.setImageResource(R.drawable.ic_favorite);
        } else {
            holder.ivIcon.setImageResource(R.drawable.ic_playlist);
        }
        if (playlist.getCoverPath() != null && !playlist.getCoverPath().isEmpty()) {
            Glide.with(context)
                    .load(playlist.getCoverPath())
                    .placeholder(R.drawable.ic_playlist)
                    .into(holder.ivCover);
            holder.ivCover.setVisibility(View.VISIBLE);
            holder.ivIcon.setVisibility(View.GONE);
        } else {
            holder.ivCover.setVisibility(View.GONE);
            holder.ivIcon.setVisibility(View.VISIBLE);
        }
        holder.itemView.setOnClickListener(v -> {
            if (itemClickListener != null) {
                itemClickListener.onItemClick(position, playlist);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class PlaylistViewHolder extends RecyclerView.ViewHolder {
        ImageView ivCover;
        ImageView ivIcon;
        TextView tvName;
        TextView tvCount;

        PlaylistViewHolder(View itemView) {
            super(itemView);
            ivCover = itemView.findViewById(R.id.iv_cover);
            ivIcon = itemView.findViewById(R.id.iv_icon);
            tvName = itemView.findViewById(R.id.tv_name);
            tvCount = itemView.findViewById(R.id.tv_count);
        }
    }
}
