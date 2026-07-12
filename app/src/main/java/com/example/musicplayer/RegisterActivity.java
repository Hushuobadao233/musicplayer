package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.User;
import com.example.musicplayer.model.VerificationCode;
import com.example.musicplayer.ui.BaseActivity;
import com.example.musicplayer.util.StringUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;

public class RegisterActivity extends BaseActivity {

    private TextInputLayout tilPhone, tilCode, tilPassword, tilConfirmPassword;
    private EditText etPhone, etCode, etPassword, etConfirmPassword;
    private MaterialButton btnGetCode, btnRegister;
    private ImageView ivBack;
    private TextView tvGoLogin;

    private UserDao userDao;
    private PlaylistDao playlistDao;
    private CountDownTimer codeTimer;
    private VerificationCode currentCode;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);
        userDao = new UserDao(this);
        playlistDao = new PlaylistDao(this);
        initViews();
    }

    private void initViews() {
        tilPhone = findViewById(R.id.til_phone);
        tilCode = findViewById(R.id.til_code);
        tilPassword = findViewById(R.id.til_password);
        tilConfirmPassword = findViewById(R.id.til_confirm_password);
        etPhone = findViewById(R.id.et_phone);
        etCode = findViewById(R.id.et_code);
        etPassword = findViewById(R.id.et_password);
        etConfirmPassword = findViewById(R.id.et_confirm_password);
        btnGetCode = findViewById(R.id.btn_get_code);
        btnRegister = findViewById(R.id.btn_register);
        ivBack = findViewById(R.id.iv_back);
        tvGoLogin = findViewById(R.id.tv_go_login);

        ivBack.setOnClickListener(v -> finish());
        tvGoLogin.setOnClickListener(v -> {
            finish();
        });
        btnGetCode.setOnClickListener(v -> requestCode());
        btnRegister.setOnClickListener(v -> doRegister());
    }

    private void requestCode() {
        String phone = etPhone.getText().toString().trim();
        tilPhone.setErrorEnabled(false);
        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError(getString(R.string.please_enter_phone));
            return;
        }
        if (!StringUtils.isValidPhone(phone)) {
            tilPhone.setError(getString(R.string.please_enter_valid_phone));
            return;
        }
        if (userDao.existsByPhone(phone)) {
            tilPhone.setError("该手机号已注册");
            return;
        }
        currentCode = new VerificationCode(phone, VerificationCode.PURPOSE_REGISTER);
        String codeJson = new Gson().toJson(currentCode);
        prefs.saveLastCode(codeJson);
        toast(getString(R.string.code_sent) + "（测试码：" + currentCode.getCode() + "）");
        startCountdown();
    }

    private void startCountdown() {
        btnGetCode.setEnabled(false);
        if (codeTimer != null) codeTimer.cancel();
        codeTimer = new CountDownTimer(60 * 1000, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                btnGetCode.setText(millisUntilFinished / 1000 + "s");
            }

            @Override
            public void onFinish() {
                btnGetCode.setEnabled(true);
                btnGetCode.setText(R.string.resend_code);
            }
        };
        codeTimer.start();
    }

    private void doRegister() {
        String phone = etPhone.getText().toString().trim();
        String codeStr = etCode.getText().toString().trim();
        String password = etPassword.getText().toString();
        String confirmPassword = etConfirmPassword.getText().toString();

        tilPhone.setErrorEnabled(false);
        tilCode.setErrorEnabled(false);
        tilPassword.setErrorEnabled(false);
        tilConfirmPassword.setErrorEnabled(false);

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError(getString(R.string.please_enter_phone));
            return;
        }
        if (!StringUtils.isValidPhone(phone)) {
            tilPhone.setError(getString(R.string.please_enter_valid_phone));
            return;
        }
        if (TextUtils.isEmpty(codeStr)) {
            tilCode.setError(getString(R.string.please_enter_code));
            return;
        }
        if (!StringUtils.isValidVerificationCode(codeStr)) {
            tilCode.setError("请输入6位验证码");
            return;
        }
        if (TextUtils.isEmpty(password)) {
            tilPassword.setError(getString(R.string.please_enter_password));
            return;
        }
        if (!StringUtils.isValidPassword(password)) {
            tilPassword.setError(getString(R.string.password_length_error));
            return;
        }
        if (!password.equals(confirmPassword)) {
            tilConfirmPassword.setError(getString(R.string.password_not_match));
            return;
        }

        if (currentCode == null) {
            String lastJson = prefs.getLastCode();
            if (!lastJson.isEmpty()) {
                try {
                    currentCode = new Gson().fromJson(lastJson, VerificationCode.class);
                } catch (Exception ignored) {
                }
            }
        }
        if (currentCode == null || !currentCode.matches(phone, codeStr, VerificationCode.PURPOSE_REGISTER)) {
            tilCode.setError("验证码错误或已过期");
            return;
        }

        if (userDao.existsByPhone(phone)) {
            tilPhone.setError("该手机号已注册");
            return;
        }

        User user = new User();
        user.setPhone(phone);
        user.setPassword(password);
        user.setNickname(StringUtils.generateRandomNickname());
        user.setNewUser(true);
        long userId = userDao.register(user);
        if (userId <= 0) {
            toast("注册失败，请重试");
            return;
        }

        playlistDao.createFavoriteIfNotExists(userId);
        prefs.setCurrentUserId(userId);
        prefs.clearLastCode();
        toast(getString(R.string.register_success));

        Intent intent = new Intent(this, GuideActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (codeTimer != null) codeTimer.cancel();
    }
}
