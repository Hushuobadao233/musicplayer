package com.example.musicplayer;

import android.content.Intent;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.text.TextUtils;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;

import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.VerificationCode;
import com.example.musicplayer.ui.BaseActivity;
import com.example.musicplayer.util.StringUtils;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputLayout;
import com.google.gson.Gson;

public class ForgotPasswordActivity extends BaseActivity {

    public static final String EXTRA_PURPOSE = "extra_purpose";
    public static final int PURPOSE_FORGOT = 1;
    public static final int PURPOSE_CHANGE = 2;

    private TextInputLayout tilPhone, tilCode, tilPassword, tilConfirmPassword;
    private EditText etPhone, etCode, etPassword, etConfirmPassword;
    private MaterialButton btnGetCode, btnConfirm;
    private ImageView ivBack;
    private TextView tvTitle, tvSubtitle;

    private UserDao userDao;
    private CountDownTimer codeTimer;
    private VerificationCode currentCode;
    private int purpose;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);
        userDao = new UserDao(this);
        purpose = getIntent().getIntExtra(EXTRA_PURPOSE, PURPOSE_FORGOT);
        initViews();
        if (purpose == PURPOSE_CHANGE) {
            long userId = prefs.getCurrentUserId();
            if (userId > 0) {
                com.example.musicplayer.model.User user = userDao.findById(userId);
                if (user != null) {
                    etPhone.setText(user.getPhone());
                    etPhone.setEnabled(false);
                }
            }
            tvTitle.setText(R.string.change_password);
            tvSubtitle.setText("输入验证码修改登录密码");
            btnConfirm.setText(R.string.change_password);
        }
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
        btnConfirm = findViewById(R.id.btn_confirm);
        ivBack = findViewById(R.id.iv_back);
        tvTitle = findViewById(R.id.tv_title);
        tvSubtitle = findViewById(R.id.tv_subtitle);

        ivBack.setOnClickListener(v -> finish());
        btnGetCode.setOnClickListener(v -> requestCode());
        btnConfirm.setOnClickListener(v -> doConfirm());
    }

    private int getCodePurpose() {
        return purpose == PURPOSE_CHANGE
                ? VerificationCode.PURPOSE_CHANGE_PASSWORD
                : VerificationCode.PURPOSE_FORGOT_PASSWORD;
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
        if (purpose == PURPOSE_FORGOT && !userDao.existsByPhone(phone)) {
            tilPhone.setError("该手机号未注册");
            return;
        }
        currentCode = new VerificationCode(phone, getCodePurpose());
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

    private void doConfirm() {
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
        if (currentCode == null || !currentCode.matches(phone, codeStr, getCodePurpose())) {
            tilCode.setError("验证码错误或已过期");
            return;
        }

        boolean ok = userDao.updatePassword(phone, password);
        if (!ok) {
            toast("操作失败，请重试");
            return;
        }
        prefs.clearLastCode();
        toast(getString(R.string.password_changed));
        if (purpose == PURPOSE_CHANGE) {
            setResult(RESULT_OK);
            finish();
        } else {
            Intent intent = new Intent(this, LoginActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (codeTimer != null) codeTimer.cancel();
    }
}
