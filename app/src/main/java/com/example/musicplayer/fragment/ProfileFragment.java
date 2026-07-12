package com.example.musicplayer.fragment;

import android.content.Intent;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.AccountManagerActivity;
import com.example.musicplayer.EditProfileActivity;
import com.example.musicplayer.LoginActivity;
import com.example.musicplayer.PlaylistManagerActivity;
import com.example.musicplayer.R;
import com.example.musicplayer.SettingsActivity;
import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.User;
import com.example.musicplayer.ui.BaseFragment;

import de.hdodenhof.circleimageview.CircleImageView;

public class ProfileFragment extends BaseFragment {

    private ImageView ivBg;
    private CircleImageView civAvatar;
    private TextView tvNickname, tvGender, tvBirthday;
    private LinearLayout llEditProfile, llPlaylistManager, llAccount, llSettings, llLogout;

    private UserDao userDao;
    private long userId;

    @Override
    protected int getLayoutId() {
        return R.layout.fragment_profile;
    }

    @Override
    protected void initViews(View view) {
        ivBg = view.findViewById(R.id.iv_bg);
        civAvatar = view.findViewById(R.id.civ_avatar);
        tvNickname = view.findViewById(R.id.tv_nickname);
        tvGender = view.findViewById(R.id.tv_gender);
        tvBirthday = view.findViewById(R.id.tv_birthday);
        llEditProfile = view.findViewById(R.id.ll_edit_profile);
        llPlaylistManager = view.findViewById(R.id.ll_playlists);
        llAccount = view.findViewById(R.id.ll_account);
        llSettings = view.findViewById(R.id.ll_settings);
        llLogout = view.findViewById(R.id.ll_logout);
        applyBackground(ivBg);

        userId = prefs.getCurrentUserId();
        userDao = new UserDao(requireContext());

        llEditProfile.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), EditProfileActivity.class));
        });
        llPlaylistManager.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), PlaylistManagerActivity.class));
        });
        llAccount.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), AccountManagerActivity.class));
        });
        llSettings.setOnClickListener(v -> {
            startActivity(new Intent(requireContext(), SettingsActivity.class));
        });
        llLogout.setOnClickListener(v -> {
            prefs.clearCurrentUser();
            prefs.clearRemember();
            Intent intent = new Intent(requireContext(), LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            requireActivity().finish();
        });
    }

    @Override
    public void onResume() {
        super.onResume();
        applyBackground(ivBg);
        refreshInfo();
    }

    private void refreshInfo() {
        User user = userDao.findById(userId);
        if (user == null) return;
        tvNickname.setText(user.getNickname());
        tvGender.setText(user.getGenderString());
        if (user.getBirthday() != null && !user.getBirthday().isEmpty()) {
            tvBirthday.setText(user.getBirthday());
        } else {
            tvBirthday.setText("未设置");
        }
        if (user.getAvatarPath() != null && !user.getAvatarPath().isEmpty()) {
            Glide.with(this)
                    .load(user.getAvatarPath())
                    .placeholder(R.drawable.bg_avatar_default)
                    .into(civAvatar);
        } else {
            civAvatar.setImageResource(R.drawable.bg_avatar_default);
        }
    }
}
