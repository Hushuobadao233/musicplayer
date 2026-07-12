package com.example.musicplayer.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.musicplayer.model.User;
import com.example.musicplayer.util.StringUtils;

import java.util.ArrayList;
import java.util.List;

public class UserDao {

    private final DatabaseHelper dbHelper;

    public UserDao(Context context) {
        dbHelper = new DatabaseHelper(context.getApplicationContext());
    }

    public long register(User user) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_USER_PHONE, user.getPhone());
        cv.put(DatabaseHelper.COL_USER_PASSWORD, StringUtils.md5(user.getPassword()));
        cv.put(DatabaseHelper.COL_USER_NICKNAME, user.getNickname());
        cv.put(DatabaseHelper.COL_USER_AVATAR, user.getAvatarPath());
        cv.put(DatabaseHelper.COL_USER_BIRTHDAY, user.getBirthday());
        cv.put(DatabaseHelper.COL_USER_GENDER, user.getGender());
        cv.put(DatabaseHelper.COL_USER_CREATE_TIME, user.getCreateTime());
        cv.put(DatabaseHelper.COL_USER_IS_NEW, user.isNewUser() ? 1 : 0);
        long id = db.insert(DatabaseHelper.TABLE_USERS, null, cv);
        if (id > 0) user.setId(id);
        return id;
    }

    public User login(String phone, String password) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] columns = getAllColumns();
        String selection = DatabaseHelper.COL_USER_PHONE + "=? AND " + DatabaseHelper.COL_USER_PASSWORD + "=?";
        String[] args = {phone, StringUtils.md5(password)};
        Cursor cursor = db.query(DatabaseHelper.TABLE_USERS, columns, selection, args, null, null, null);
        User user = cursorToUser(cursor);
        if (cursor != null) cursor.close();
        return user;
    }

    public User findByPhone(String phone) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] columns = getAllColumns();
        String selection = DatabaseHelper.COL_USER_PHONE + "=?";
        String[] args = {phone};
        Cursor cursor = db.query(DatabaseHelper.TABLE_USERS, columns, selection, args, null, null, null);
        User user = cursorToUser(cursor);
        if (cursor != null) cursor.close();
        return user;
    }

    public User findById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String[] columns = getAllColumns();
        String selection = DatabaseHelper.COL_ID + "=?";
        String[] args = {String.valueOf(id)};
        Cursor cursor = db.query(DatabaseHelper.TABLE_USERS, columns, selection, args, null, null, null);
        User user = cursorToUser(cursor);
        if (cursor != null) cursor.close();
        return user;
    }

    public boolean updatePassword(String phone, String newPassword) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_USER_PASSWORD, StringUtils.md5(newPassword));
        String where = DatabaseHelper.COL_USER_PHONE + "=?";
        String[] args = {phone};
        int rows = db.update(DatabaseHelper.TABLE_USERS, cv, where, args);
        return rows > 0;
    }

    public boolean updateUser(User user) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_USER_NICKNAME, user.getNickname());
        cv.put(DatabaseHelper.COL_USER_AVATAR, user.getAvatarPath());
        cv.put(DatabaseHelper.COL_USER_BIRTHDAY, user.getBirthday());
        cv.put(DatabaseHelper.COL_USER_GENDER, user.getGender());
        cv.put(DatabaseHelper.COL_USER_IS_NEW, user.isNewUser() ? 1 : 0);
        String where = DatabaseHelper.COL_ID + "=?";
        String[] args = {String.valueOf(user.getId())};
        int rows = db.update(DatabaseHelper.TABLE_USERS, cv, where, args);
        return rows > 0;
    }

    public boolean markNotNew(long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_USER_IS_NEW, 0);
        String where = DatabaseHelper.COL_ID + "=?";
        String[] args = {String.valueOf(userId)};
        int rows = db.update(DatabaseHelper.TABLE_USERS, cv, where, args);
        return rows > 0;
    }

    public boolean existsByPhone(String phone) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_USER_PHONE + "=?";
        String[] args = {phone};
        Cursor cursor = db.query(DatabaseHelper.TABLE_USERS, new String[]{DatabaseHelper.COL_ID},
                selection, args, null, null, null);
        boolean exists = cursor != null && cursor.moveToFirst();
        if (cursor != null) cursor.close();
        return exists;
    }

    private String[] getAllColumns() {
        return new String[]{
                DatabaseHelper.COL_ID,
                DatabaseHelper.COL_USER_PHONE,
                DatabaseHelper.COL_USER_PASSWORD,
                DatabaseHelper.COL_USER_NICKNAME,
                DatabaseHelper.COL_USER_AVATAR,
                DatabaseHelper.COL_USER_BIRTHDAY,
                DatabaseHelper.COL_USER_GENDER,
                DatabaseHelper.COL_USER_CREATE_TIME,
                DatabaseHelper.COL_USER_IS_NEW
        };
    }

    private User cursorToUser(Cursor cursor) {
        if (cursor == null || !cursor.moveToFirst()) return null;
        User user = new User();
        user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
        user.setPhone(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PHONE)));
        user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PASSWORD)));
        user.setNickname(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_NICKNAME)));
        user.setAvatarPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_AVATAR)));
        user.setBirthday(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_BIRTHDAY)));
        user.setGender(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_GENDER)));
        user.setCreateTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_CREATE_TIME)));
        user.setNewUser(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_IS_NEW)) == 1);
        return user;
    }

    private List<User> cursorToUserList(Cursor cursor) {
        List<User> list = new ArrayList<>();
        if (cursor == null) return list;
        while (cursor.moveToNext()) {
            User user = new User();
            user.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
            user.setPhone(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PHONE)));
            user.setPassword(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_PASSWORD)));
            user.setNickname(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_NICKNAME)));
            user.setAvatarPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_AVATAR)));
            user.setBirthday(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_BIRTHDAY)));
            user.setGender(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_GENDER)));
            user.setCreateTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_CREATE_TIME)));
            user.setNewUser(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_USER_IS_NEW)) == 1);
            list.add(user);
        }
        return list;
    }
}
