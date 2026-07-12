package com.example.musicplayer.db;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DatabaseHelper extends SQLiteOpenHelper {

    private static final String DB_NAME = "music_player.db";
    private static final int DB_VERSION = 1;

    public static final String TABLE_USERS = "users";
    public static final String TABLE_MUSICS = "musics";
    public static final String TABLE_PLAYLISTS = "playlists";
    public static final String TABLE_PLAYLIST_MUSIC = "playlist_music";

    public static final String COL_ID = "_id";

    public static final String COL_USER_PHONE = "phone";
    public static final String COL_USER_PASSWORD = "password";
    public static final String COL_USER_NICKNAME = "nickname";
    public static final String COL_USER_AVATAR = "avatar_path";
    public static final String COL_USER_BIRTHDAY = "birthday";
    public static final String COL_USER_GENDER = "gender";
    public static final String COL_USER_CREATE_TIME = "create_time";
    public static final String COL_USER_IS_NEW = "is_new";

    public static final String COL_MUSIC_TITLE = "title";
    public static final String COL_MUSIC_ARTIST = "artist";
    public static final String COL_MUSIC_ALBUM = "album";
    public static final String COL_MUSIC_PATH = "path";
    public static final String COL_MUSIC_COVER = "cover_path";
    public static final String COL_MUSIC_DURATION = "duration";
    public static final String COL_MUSIC_SIZE = "size";
    public static final String COL_MUSIC_SOURCE = "source_type";
    public static final String COL_MUSIC_SEARCH_ID = "search_id";
    public static final String COL_MUSIC_DOWNLOAD_URL = "download_url";
    public static final String COL_MUSIC_ADD_TIME = "add_time";
    public static final String COL_MUSIC_USER_ID = "user_id";

    public static final String COL_PLAYLIST_NAME = "name";
    public static final String COL_PLAYLIST_COVER = "cover_path";
    public static final String COL_PLAYLIST_USER_ID = "user_id";
    public static final String COL_PLAYLIST_CREATE_TIME = "create_time";

    public static final String COL_REF_PLAYLIST_ID = "playlist_id";
    public static final String COL_REF_MUSIC_ID = "music_id";
    public static final String COL_REF_ADD_TIME = "add_time";

    private static final String CREATE_USERS = "CREATE TABLE " + TABLE_USERS + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_USER_PHONE + " TEXT UNIQUE NOT NULL, "
            + COL_USER_PASSWORD + " TEXT NOT NULL, "
            + COL_USER_NICKNAME + " TEXT, "
            + COL_USER_AVATAR + " TEXT, "
            + COL_USER_BIRTHDAY + " TEXT, "
            + COL_USER_GENDER + " INTEGER DEFAULT 0, "
            + COL_USER_CREATE_TIME + " INTEGER, "
            + COL_USER_IS_NEW + " INTEGER DEFAULT 1);";

    private static final String CREATE_MUSICS = "CREATE TABLE " + TABLE_MUSICS + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_MUSIC_TITLE + " TEXT, "
            + COL_MUSIC_ARTIST + " TEXT, "
            + COL_MUSIC_ALBUM + " TEXT, "
            + COL_MUSIC_PATH + " TEXT, "
            + COL_MUSIC_COVER + " TEXT, "
            + COL_MUSIC_DURATION + " INTEGER DEFAULT 0, "
            + COL_MUSIC_SIZE + " INTEGER DEFAULT 0, "
            + COL_MUSIC_SOURCE + " INTEGER DEFAULT 0, "
            + COL_MUSIC_SEARCH_ID + " TEXT, "
            + COL_MUSIC_DOWNLOAD_URL + " TEXT, "
            + COL_MUSIC_ADD_TIME + " INTEGER, "
            + COL_MUSIC_USER_ID + " INTEGER);";

    private static final String CREATE_PLAYLISTS = "CREATE TABLE " + TABLE_PLAYLISTS + " ("
            + COL_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
            + COL_PLAYLIST_NAME + " TEXT NOT NULL, "
            + COL_PLAYLIST_COVER + " TEXT, "
            + COL_PLAYLIST_USER_ID + " INTEGER, "
            + COL_PLAYLIST_CREATE_TIME + " INTEGER);";

    private static final String CREATE_PLAYLIST_MUSIC = "CREATE TABLE " + TABLE_PLAYLIST_MUSIC + " ("
            + COL_REF_PLAYLIST_ID + " INTEGER NOT NULL, "
            + COL_REF_MUSIC_ID + " INTEGER NOT NULL, "
            + COL_REF_ADD_TIME + " INTEGER, "
            + "PRIMARY KEY (" + COL_REF_PLAYLIST_ID + ", " + COL_REF_MUSIC_ID + "));";

    public DatabaseHelper(Context context) {
        super(context, DB_NAME, null, DB_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        db.execSQL(CREATE_USERS);
        db.execSQL(CREATE_MUSICS);
        db.execSQL(CREATE_PLAYLISTS);
        db.execSQL(CREATE_PLAYLIST_MUSIC);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLAYLIST_MUSIC);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_PLAYLISTS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_MUSICS);
        db.execSQL("DROP TABLE IF EXISTS " + TABLE_USERS);
        onCreate(db);
    }
}
