package com.example.musicplayer.db;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;

import com.example.musicplayer.model.Music;
import com.example.musicplayer.model.Playlist;

import java.util.ArrayList;
import java.util.List;

public class PlaylistDao {

    private final DatabaseHelper dbHelper;

    public PlaylistDao(Context context) {
        dbHelper = new DatabaseHelper(context.getApplicationContext());
    }

    public long create(Playlist playlist, long userId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_PLAYLIST_NAME, playlist.getName());
        cv.put(DatabaseHelper.COL_PLAYLIST_COVER, playlist.getCoverPath());
        cv.put(DatabaseHelper.COL_PLAYLIST_USER_ID, userId);
        cv.put(DatabaseHelper.COL_PLAYLIST_CREATE_TIME, playlist.getCreateTime());
        long id = db.insert(DatabaseHelper.TABLE_PLAYLISTS, null, cv);
        if (id > 0) playlist.setId(id);
        return id;
    }

    public boolean delete(long playlistId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        db.delete(DatabaseHelper.TABLE_PLAYLIST_MUSIC,
                DatabaseHelper.COL_REF_PLAYLIST_ID + "=?", new String[]{String.valueOf(playlistId)});
        int rows = db.delete(DatabaseHelper.TABLE_PLAYLISTS,
                DatabaseHelper.COL_ID + "=?", new String[]{String.valueOf(playlistId)});
        return rows > 0;
    }

    public boolean rename(long playlistId, String newName) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_PLAYLIST_NAME, newName);
        int rows = db.update(DatabaseHelper.TABLE_PLAYLISTS, cv,
                DatabaseHelper.COL_ID + "=?", new String[]{String.valueOf(playlistId)});
        return rows > 0;
    }

    public List<Playlist> findByUser(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_PLAYLIST_USER_ID + "=?";
        String[] args = {String.valueOf(userId)};
        String order = DatabaseHelper.COL_PLAYLIST_CREATE_TIME + " ASC";
        Cursor cursor = db.query(DatabaseHelper.TABLE_PLAYLISTS, getPlaylistColumns(),
                selection, args, null, null, order);
        List<Playlist> list = cursorToPlaylistList(cursor, db);
        if (cursor != null) cursor.close();
        return list;
    }

    public Playlist findById(long playlistId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.query(DatabaseHelper.TABLE_PLAYLISTS, getPlaylistColumns(),
                DatabaseHelper.COL_ID + "=?", new String[]{String.valueOf(playlistId)},
                null, null, null);
        Playlist playlist = cursorToPlaylist(cursor, db);
        if (cursor != null) cursor.close();
        return playlist;
    }

    public Playlist findFavoritePlaylist(long userId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_PLAYLIST_USER_ID + "=? AND " + DatabaseHelper.COL_PLAYLIST_NAME + "=?";
        String[] args = {String.valueOf(userId), Playlist.FAVORITE_PLAYLIST_NAME};
        Cursor cursor = db.query(DatabaseHelper.TABLE_PLAYLISTS, getPlaylistColumns(),
                selection, args, null, null, null);
        Playlist playlist = cursorToPlaylist(cursor, db);
        if (cursor != null) cursor.close();
        return playlist;
    }

    public long createFavoriteIfNotExists(long userId) {
        Playlist existing = findFavoritePlaylist(userId);
        if (existing != null) return existing.getId();
        Playlist fav = new Playlist();
        fav.setName(Playlist.FAVORITE_PLAYLIST_NAME);
        return create(fav, userId);
    }

    public boolean addMusic(long playlistId, long musicId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues cv = new ContentValues();
        cv.put(DatabaseHelper.COL_REF_PLAYLIST_ID, playlistId);
        cv.put(DatabaseHelper.COL_REF_MUSIC_ID, musicId);
        cv.put(DatabaseHelper.COL_REF_ADD_TIME, System.currentTimeMillis());
        long result = db.insertWithOnConflict(DatabaseHelper.TABLE_PLAYLIST_MUSIC, null, cv,
                SQLiteDatabase.CONFLICT_IGNORE);
        return result != -1;
    }

    public boolean removeMusic(long playlistId, long musicId) {
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        String where = DatabaseHelper.COL_REF_PLAYLIST_ID + "=? AND " + DatabaseHelper.COL_REF_MUSIC_ID + "=?";
        String[] args = {String.valueOf(playlistId), String.valueOf(musicId)};
        int rows = db.delete(DatabaseHelper.TABLE_PLAYLIST_MUSIC, where, args);
        return rows > 0;
    }

    public boolean isMusicInPlaylist(long playlistId, long musicId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_REF_PLAYLIST_ID + "=? AND " + DatabaseHelper.COL_REF_MUSIC_ID + "=?";
        String[] args = {String.valueOf(playlistId), String.valueOf(musicId)};
        Cursor cursor = db.query(DatabaseHelper.TABLE_PLAYLIST_MUSIC,
                new String[]{DatabaseHelper.COL_REF_MUSIC_ID},
                selection, args, null, null, null);
        boolean exists = cursor != null && cursor.moveToFirst();
        if (cursor != null) cursor.close();
        return exists;
    }

    public List<Music> getMusicsInPlaylist(long playlistId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String sql = "SELECT m.* FROM " + DatabaseHelper.TABLE_MUSICS + " m "
                + "INNER JOIN " + DatabaseHelper.TABLE_PLAYLIST_MUSIC + " pm "
                + "ON m." + DatabaseHelper.COL_ID + " = pm." + DatabaseHelper.COL_REF_MUSIC_ID + " "
                + "WHERE pm." + DatabaseHelper.COL_REF_PLAYLIST_ID + " = ? "
                + "ORDER BY pm." + DatabaseHelper.COL_REF_ADD_TIME + " DESC";
        Cursor cursor = db.rawQuery(sql, new String[]{String.valueOf(playlistId)});
        List<Music> list = cursorToMusicListFromRaw(cursor);
        if (cursor != null) cursor.close();
        return list;
    }

    public int getMusicCount(long playlistId) {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        String selection = DatabaseHelper.COL_REF_PLAYLIST_ID + "=?";
        String[] args = {String.valueOf(playlistId)};
        Cursor cursor = db.query(DatabaseHelper.TABLE_PLAYLIST_MUSIC,
                new String[]{"COUNT(*)"}, selection, args, null, null, null);
        int count = 0;
        if (cursor != null && cursor.moveToFirst()) {
            count = cursor.getInt(0);
        }
        if (cursor != null) cursor.close();
        return count;
    }

    private String[] getPlaylistColumns() {
        return new String[]{
                DatabaseHelper.COL_ID,
                DatabaseHelper.COL_PLAYLIST_NAME,
                DatabaseHelper.COL_PLAYLIST_COVER,
                DatabaseHelper.COL_PLAYLIST_USER_ID,
                DatabaseHelper.COL_PLAYLIST_CREATE_TIME
        };
    }

    private Playlist cursorToPlaylist(Cursor cursor, SQLiteDatabase db) {
        if (cursor == null || !cursor.moveToFirst()) return null;
        Playlist p = new Playlist();
        p.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
        p.setName(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_NAME)));
        p.setCoverPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_COVER)));
        p.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_USER_ID)));
        p.setCreateTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_CREATE_TIME)));
        p.setMusicCount(getMusicCount(p.getId()));
        return p;
    }

    private List<Playlist> cursorToPlaylistList(Cursor cursor, SQLiteDatabase db) {
        List<Playlist> list = new ArrayList<>();
        if (cursor == null) return list;
        while (cursor.moveToNext()) {
            Playlist p = new Playlist();
            p.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
            p.setName(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_NAME)));
            p.setCoverPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_COVER)));
            p.setUserId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_USER_ID)));
            p.setCreateTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_PLAYLIST_CREATE_TIME)));
            p.setMusicCount(getMusicCount(p.getId()));
            list.add(p);
        }
        return list;
    }

    private List<Music> cursorToMusicListFromRaw(Cursor cursor) {
        List<Music> list = new ArrayList<>();
        if (cursor == null) return list;
        while (cursor.moveToNext()) {
            Music music = new Music();
            try {
                music.setId(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_ID)));
                music.setTitle(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_TITLE)));
                music.setArtist(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ARTIST)));
                music.setAlbum(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ALBUM)));
                music.setPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_PATH)));
                music.setCoverPath(cursor.getString(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_COVER)));
                music.setDuration(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_DURATION)));
                music.setSize(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SIZE)));
                music.setSourceType(cursor.getInt(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_SOURCE)));
                music.setAddTime(cursor.getLong(cursor.getColumnIndexOrThrow(DatabaseHelper.COL_MUSIC_ADD_TIME)));
                list.add(music);
            } catch (Exception ignored) {
            }
        }
        return list;
    }
}
