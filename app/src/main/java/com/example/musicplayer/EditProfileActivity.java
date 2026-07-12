package com.example.musicplayer;

import android.app.DatePickerDialog;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.provider.DocumentsContract;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.TextView;

import com.bumptech.glide.Glide;
import com.example.musicplayer.db.UserDao;
import com.example.musicplayer.model.User;
import com.example.musicplayer.ui.BaseActivity;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.Calendar;
import java.util.Locale;

import de.hdodenhof.circleimageview.CircleImageView;

public class EditProfileActivity extends BaseActivity {

    private static final int REQ_PICK_AVATAR = 2001;

    private ImageView ivBack;
    private TextView tvSave, tvBirthday;
    private EditText etNickname;
    private RadioGroup rgGender;
    private RadioButton rbMale, rbFemale, rbSecret;
    private CircleImageView civAvatar;
    private View llAvatarRow, llBirthdayRow;
    private UserDao userDao;
    private long userId;
    private User user;
    private String avatarPath;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_profile);
        userId = prefs.getCurrentUserId();
        userDao = new UserDao(this);
        initViews();
        loadUser();
    }

    private void initViews() {
        ivBack = findViewById(R.id.iv_back);
        tvSave = findViewById(R.id.tv_save);
        tvBirthday = findViewById(R.id.tv_birthday);
        etNickname = findViewById(R.id.et_nickname);
        rgGender = findViewById(R.id.rg_gender);
        rbMale = findViewById(R.id.rb_male);
        rbFemale = findViewById(R.id.rb_female);
        rbSecret = findViewById(R.id.rb_secret);
        civAvatar = findViewById(R.id.civ_avatar);
        llAvatarRow = findViewById(R.id.ll_avatar_row);
        llBirthdayRow = findViewById(R.id.ll_birthday_row);

        ivBack.setOnClickListener(v -> finish());
        tvSave.setOnClickListener(v -> save());
        llAvatarRow.setOnClickListener(v -> pickAvatar());
        llBirthdayRow.setOnClickListener(v -> pickBirthday());
    }

    private void loadUser() {
        user = userDao.findById(userId);
        if (user == null) { finish(); return; }
        etNickname.setText(user.getNickname());
        avatarPath = user.getAvatarPath();
        if (avatarPath != null && !avatarPath.isEmpty()) {
            Glide.with(this).load(new File(avatarPath)).placeholder(R.color.default_avatar_green).into(civAvatar);
        } else {
            civAvatar.setImageResource(R.color.default_avatar_green);
        }
        setGender(user.getGender());
        if (user.getBirthday() != null && !user.getBirthday().isEmpty()) {
            tvBirthday.setText(user.getBirthday());
            tvBirthday.setTextColor(getResources().getColor(R.color.text_primary));
        }
    }

    private void setGender(int g) {
        if (g == User.GENDER_MALE) rgGender.check(R.id.rb_male);
        else if (g == User.GENDER_FEMALE) rgGender.check(R.id.rb_female);
        else rgGender.check(R.id.rb_secret);
    }

    private int getGender() {
        int id = rgGender.getCheckedRadioButtonId();
        if (id == R.id.rb_male) return User.GENDER_MALE;
        if (id == R.id.rb_female) return User.GENDER_FEMALE;
        return User.GENDER_SECRET;
    }

    private void pickAvatar() {
        Intent intent = new Intent(Intent.ACTION_GET_CONTENT);
        intent.setType("image/*");
        startActivityForResult(Intent.createChooser(intent, "选择头像"), REQ_PICK_AVATAR);
    }

    private void pickBirthday() {
        Calendar c = Calendar.getInstance();
        int year = c.get(Calendar.YEAR);
        int month = c.get(Calendar.MONTH);
        int day = c.get(Calendar.DAY_OF_MONTH);
        new DatePickerDialog(this, (view, y, m, d) -> {
            String str = String.format(Locale.CHINA, "%04d-%02d-%02d", y, m + 1, d);
            tvBirthday.setText(str);
            tvBirthday.setTextColor(getResources().getColor(R.color.text_primary));
        }, year, month, day).show();
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == REQ_PICK_AVATAR && resultCode == RESULT_OK && data != null && data.getData() != null) {
            Uri uri = data.getData();
            String saved = copyToAvatarDir(uri);
            if (saved != null) {
                avatarPath = saved;
                Glide.with(this).load(new File(saved)).into(civAvatar);
            } else {
                toast("头像保存失败");
            }
        }
    }

    private String copyToAvatarDir(Uri uri) {
        try {
            File dir = new File(getFilesDir(), "avatars");
            if (!dir.exists()) dir.mkdirs();
            File target = new File(dir, "user_" + userId + "_" + System.currentTimeMillis() + ".jpg");
            InputStream is = getContentResolver().openInputStream(uri);
            FileOutputStream fos = new FileOutputStream(target);
            byte[] buf = new byte[4096];
            int n;
            while ((n = is.read(buf)) > 0) fos.write(buf, 0, n);
            is.close();
            fos.close();
            return target.getAbsolutePath();
        } catch (IOException e) {
            return null;
        }
    }

    private void save() {
        String nick = etNickname.getText().toString().trim();
        if (nick.isEmpty()) { toast("昵称不能为空"); return; }
        user.setNickname(nick);
        user.setAvatarPath(avatarPath);
        user.setGender(getGender());
        String birthday = tvBirthday.getText().toString().trim();
        if (birthday.equals(getString(R.string.birthday_empty))) birthday = "";
        user.setBirthday(birthday);
        boolean ok = userDao.updateUser(user);
        if (ok) { toast("保存成功"); finish(); }
        else toast("保存失败");
    }
}
