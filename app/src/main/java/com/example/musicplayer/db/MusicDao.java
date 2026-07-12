package com.example.musicplayer.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.musicplayer.model.Music;

import java.util.ArrayList;
import java.util.List;

public class MusicDao {

    private final DatabaseHelper dbHelper;

    public MusicDao(Context context) {
        dbHelper = new DatabaseHelper(context.getApplicationContext());
    }

    public long insert(Music music, long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = buildContentValues(music, userId);
        long id = db.insert(DatabaseHelper.TABLE_MUSICS, null, cv);
        if (id > 0) music.setId(id);
        return id;
    }

    public long insertOrUpdateLocal(Music music, long userId) {
        Music existing = findByPathAndUser(music.getPath(), userId);
        if (existing != null) {
            music.setId(existing.getId());
            update(music, userId);
            return existing.getId();
        }
        return insert(music, userId);
    }

    public boolean update(Music music, long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = buildContentValues(music, userId);
        String where = DatabaseHelper.COL_ID + "=?";
        String[] args = {String.valueOf(music.getId())};
        int rows = db.update(DatabaseHelper.TABLE_MUSICS, cv, where, args);
        return rows > 0;
    }

    public boolean delete(long id) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        int rows = db.delete(DatabaseHelper.TABLE_MUSICS, DatabaseHelper.COL_ID + "=?", new String[]{String.valueOf(id)});
        return rows > 0;
    }

    public Music findById(long id) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(DatabaseHelper.TABLE_MUSICS, getAllColumns(),
                DatabaseHelper.COL_ID + "=?", new String[]{String.valueOf(id)},
                null, null, null);
        Music music = cursorToMusic(cursor);
        if (cursor != null) cursor.close();
        return music;
    }

    public Music findByPathAndUser(String path, long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_MUSIC_PATH + "=? AND " + DatabaseHelper.COL_MUSIC_USER_ID + "=?";
        String[] args = {path, String.valueOf(userId)};
        Cursor cursor = db.query(DatabaseHelper.TABLE_MUSICS, getAllColumns(), selection, args, null, null, null);
        Music music = cursorToMusic(cursor);
        if (cursor != null) cursor.close();
        return music;
    }

    public List<Music> findByUserAndSource(long userId, int sourceType) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_MUSIC_USER_ID + "=? AND " + DatabaseHelper.COL_MUSIC_SOURCE + "=?";
        String[] args = {String.valueOf(userId), String.valueOf(sourceType)};
        String order = DatabaseHelper.COL_MUSIC_ADD_TIME + " DESC";
        Cursor cursor = db.query(DatabaseHelper.TABLE_MUSICS, getAllColumns(), selection, args, null, null, order);
        List<Music> list = cursorToMusicList(cursor);
        if (cursor != null) cursor.close();
        return list;
    }

    public List<Music> findLocalOrDownloaded(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_MUSIC_USER_ID + "=? AND "
                + "(" + DatabaseHelper.COL_MUSIC_SOURCE + "=? OR " + DatabaseHelper.COL_MUSIC_SOURCE + "=?)";
        String[] args = {String.valueOf(userId), String.valueOf(Music.SOURCE_LOCAL), String.valueOf(Music.SOURCE_DOWNLOADED)};
        String order = DatabaseHelper.COL_MUSIC_ADD_TIME + " DESC";
        Cursor cursor = db.query(DatabaseHelper.TABLE_MUSICS, getAllColumns(), selection, args, null, null, order);
        List<Music> list = cursorToMusicList(cursor);
        if (cursor != null) cursor.close();
        return list;
    }

    public List<Music> searchByKeyword(long userId, String keyword) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String likeKeyword = "%" + keyword + "%";
        String selection = DatabaseHelper.COL_MUSIC_USER_ID + "=? AND ("
                + DatabaseHelper.COL_MUSIC_TITLE + " LIKE ? OR "
                + DatabaseHelper.COL_MUSIC_ARTIST + " LIKE ? OR "
                + DatabaseHelper.COL_MUSIC_ALBUM + " LIKE ?)";
        String[] args = {String.valueOf(userId), likeKeyword, likeKeyword, likeKeyword};
        String order = "CASE WHEN " + DatabaseHelper.COL_MUSIC_TITLE + " LIKE ? THEN 0 "
                + "WHEN " + DatabaseHelper.COL_MUSIC_ARTIST + " LIKE ? THEN 1 ELSE 2 END, "
                + DatabaseHelper.COL_MUSIC_TITLE + " ASC";
        Cursor cursor = db.query(DatabaseHelper.TABLE_MUSICS, getAllColumns(), selection,
                new String[]{String.valueOf(userId), likeKeyword, likeKeyword, likeKeyword,
                        likeKeyword, likeKeyword},
                null, null, order);
        List<Music> list = cursorToMusicList(cursor);
        if (cursor != null) cursor.close();
        return list;
    }

    private ContentValues buildContentValues(Music music, long userId) {
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_MUSIC_TITLE, music.getTitle());
        cv.put(DatabaseHelper.COL_MUSIC_ARTIST, music.getArtist());
        cv.put(DatabaseHelper.COL_MUSIC_ALBUM, music.getAlbum());
        cv.put(DatabaseHelper.COL_MUSIC_PATH, music.getPath());
        cv.put(DatabaseHelper.COL_MUSIC_COVER, music.getCoverPath());
        cv.put(DatabaseHelper.COL_MUSIC_DURATION, music.getDuration());
        cv.put(DatabaseHelper.COL_MUSIC_SIZE, music.getSize());
        cv.put(DatabaseHelper.COL_MUSIC_SOURCE, music.getSourceType());
        cv.put(DatabaseHelper.COL_MUSIC_SEARCH_ID, music.getSearchId());
        cv.put(DatabaseHelper.COL_MUSIC_DOWNLOAD_URL, music.getDownloadUrl());
        cv.put(DatabaseHelper.COL_MUSIC_ADD_TIME, music.getAddTime());
        cv.put(DatabaseHelper.COL_MUSIC_USER_ID, userId);
        return cv;
    }

    private String[] getAllColumns() {
        return new String[]{
                DatabaseHelper.COL_ID,
                DatabaseHelper.COL_MUSIC_TITLE,
                DatabaseHelper.COL_MUSIC_ARTIST,
                DatabaseHelper.COL_MUSIC_ALBUM,
                DatabaseHelper.COL_MUSIC_PATH,
                DatabaseHelper.COL_MUSIC_COVER,
                DatabaseHelper.COL_MUSIC_DURATION,
                DatabaseHelper.COL_MUSIC_SIZE,
                DatabaseHelper.COL_MUSIC_SOURCE,
                DatabaseHelper.COL_MUSIC_SEARCH_ID,
                DatabaseHelper.COL_MUSIC_DOWNLOAD_URL,
                DatabaseHelper.COL_MUSIC_ADD_TIME,
                DatabaseHelper.COL_MUSIC_USER_ID
        };
    }

    private Music cursorToMusic(Cursor cursor) {
        if (cursor == null || !cursor.moveToFirst()) return null;
        Music music = new Music();
        music.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
        music.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_TITLE)));
        music.setArtist(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ARTIST)));
        music.setAlbum(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ALBUM)));
        music.setPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_PATH)));
        music.setCoverPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_COVER)));
        music.setDuration(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_DURATION)));
        music.setSize(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SIZE)));
        music.setSourceType(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SOURCE)));
        music.setSearchId(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SEARCH_ID)));
        music.setDownloadUrl(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_DOWNLOAD_URL)));
        music.setAddTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ADD_TIME)));
        return music;
    }

    private List<Music> cursorToMusicList(Cursor cursor) {
        List<Music> list = new ArrayList<>();
        if (cursor == null) return list;
        while (cursor.moveToNext()) {
            Music music = new Music();
            music.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
            music.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_TITLE)));
            music.setArtist(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ARTIST)));
            music.setAlbum(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ALBUM)));
            music.setPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_PATH)));
            music.setCoverPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_COVER)));
            music.setDuration(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_DURATION)));
            music.setSize(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SIZE)));
            music.setSourceType(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SOURCE)));
            music.setSearchId(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SEARCH_ID)));
            music.setDownloadUrl(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_DOWNLOAD_URL)));
            music.setAddTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ADD_TIME)));
            list.add(music);
        }
        return list;
    }
}
