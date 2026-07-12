package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AlertDialog;

import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.User;
import com.example.musicplayer.ui.BaseActivity;

public class AccountManagerActivity extends BaseActivity {

    private ImageView ivBack;
    private TextView tvPhone;
    private View llChangePassword, llLogout;
    private UserDao userDao;
    private long userId;
    private User user;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_account_manager);
        userId = prefs.getCurrentUserId();
        userDao = new UserDao(this);
        initViews();
        load();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        tvPhone = findViewById(R.id.tv_phone);
        llChangePassword = findViewById(R.id.ll_change_password);
        llLogout = findViewById(R.id.ll_logout);
        ivBack.setOnClickListener(v -> finish());
        llChangePassword.setOnClickListener(v -> {
            Intent intent = new Intent(this, ForgotPasswordActivity.class);
            intent.putExtra(ForgotPasswordActivity.EXTRA_PURPOSE, ForgotPasswordActivity.PURPOSE_CHANGE);
            startActivity(intent);
        });
        llLogout.setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                    .setTitle("提示")
                    .setMessage("确定要退出登录吗？")
                    .setPositiveButton("确定", (d, w) -> {
                        prefs.clearLogin();
                        Intent intent = new Intent(this, LoginActivity.class);
                        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK);
                        startActivity(intent);
                        finish();
                    })
                    .setNegativeButton("取消", null)
                    .show();
        });
    }

    private void load() {
        user = userDao.findById(userId);
        if (user != null) tvPhone.setText(maskPhone(user.getPhone()));
    }

    private String maskPhone(String phone) {
        if (phone == null || phone.length() < 11) return phone;
        return phone.substring(0, 3) + "****" + phone.substring(7);
    }
}
