package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.TextView;

import com.example.musicplayer.db.PlaylistDao;
import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.User;
import com.example.musicplayer.ui.BaseActivity;
import com.example.musicplayer.util.StringUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;

public class LoginActivity extends BaseActivity {

    private TextInputLayout tilPhone, tilPassword;
    private EditText etPhone, etPassword;
    private CheckBox cbRemember;
    private MaterialButton btnLogin;
    private TextView tvForgot, tvGoRegister;

    private UserDao userDao;
    private PlaylistDao playlistDao;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);
        userDao = new UserDao(this);
        playlistDao = new PlaylistDao(this);
        initViews();
        fillRememberData();
        checkAutoLogin();
    }

    private void initViews() {
        tilPhone = findViewById(R.id.til_phone);
        tilPassword = findViewById(R.id.til_password);
        etPhone = findViewById(R.id.et_phone);
        etPassword = findViewById(R.id.et_password);
        cbRemember = findViewById(R.id.cb_remember);
        btnLogin = findViewById(R.id.btn_login);
        tvForgot = findViewById(R.id.tv_forgot);
        tvGoRegister = findViewById(R.id.tv_go_register);

        btnLogin.setOnClickListener(v -> doLogin());
        tvForgot.setOnClickListener(v -> {
            Intent intent = new Intent(LoginActivity.this, ForgotPasswordActivity.class);
            intent.putExtra(ForgotPasswordActivity.EXTRA_PURPOSE, ForgotPasswordActivity.PURPOSE_FORGOT);
            startActivity(intent);
        });
        tvGoRegister.setOnClickListener(v -> {
            startActivity(new Intent(LoginActivity.this, RegisterActivity.class));
        });
    }

    private void fillRememberData() {
        if (prefs.isRememberUser()) {
            cbRemember.setChecked(true);
            etPhone.setText(prefs.getRememberPhone());
            etPassword.setText(prefs.getRememberPassword());
        }
    }

    private void checkAutoLogin() {
        long userId = prefs.getCurrentUserId();
        if (userId > 0) {
            User user = userDao.findById(userId);
            if (user != null) {
                enterMain(user);
                finish();
            }
        }
    }

    private void doLogin() {
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString();

        tilPhone.setErrorEnabled(false);
        tilPassword.setErrorEnabled(false);

        if (TextUtils.isEmpty(phone)) {
            tilPhone.setError(getString(R.string.please_enter_phone));
            return;
        }
        if (!StringUtils.isValidPhone(phone)) {
            tilPhone.setError(getString(R.string.please_enter_valid_phone));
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

        User user = userDao.login(phone, password);
        if (user == null) {
            tilPassword.setError("手机号或密码错误");
            return;
        }

        prefs.setCurrentUserId(user.getId());
        playlistDao.createFavoriteIfNotExists(user.getId());
        prefs.saveRememberCredentials(user, cbRemember.isChecked());
        toast(getString(R.string.login_success));
        enterMain(user);
        finish();
    }

    private void enterMain(User user) {
        Intent intent;
        if (user.isNewUser()) {
            userDao.markNotNew(user.getId());
            user.setNewUser(false);
            intent = new Intent(this, GuideActivity.class);
        } else {
            intent = new Intent(this, MainActivity.class);
        }
        startActivity(intent);
    }
}
