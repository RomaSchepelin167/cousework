package com.example.scheduleapp;

import android.content.Context;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class DBHelper extends SQLiteOpenHelper {
    private static final String DATABASE_NAME = "schedule.db";
    private static final int DATABASE_VERSION = 4; // Увеличиваем версию!

    public static final String TABLE_SUBJECTS = "subjects";
    public static final String TABLE_TEMPLATES = "templates"; // Новая таблица

    public DBHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        // Таблица предметов
        db.execSQL("CREATE TABLE " + TABLE_SUBJECTS + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "teacher TEXT," +
                "room TEXT," +
                "day TEXT NOT NULL," +
                "start_time TEXT NOT NULL," +
                "end_time TEXT NOT NULL," +
                "color INTEGER DEFAULT -1," +
                "start_date TEXT," +
                "end_date TEXT," +
                "is_active INTEGER DEFAULT 1)");

        // Таблица шаблонов
        db.execSQL("CREATE TABLE " + TABLE_TEMPLATES + " (" +
                "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                "name TEXT NOT NULL," +
                "teacher TEXT," +
                "room TEXT," +
                "color INTEGER DEFAULT -1," +
                "use_count INTEGER DEFAULT 0)");
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 4) {
            // Добавляем таблицу шаблонов при обновлении
            db.execSQL("CREATE TABLE IF NOT EXISTS " + TABLE_TEMPLATES + " (" +
                    "id INTEGER PRIMARY KEY AUTOINCREMENT," +
                    "name TEXT NOT NULL," +
                    "teacher TEXT," +
                    "room TEXT," +
                    "color INTEGER DEFAULT -1," +
                    "use_count INTEGER DEFAULT 0)");
        } else {
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_SUBJECTS);
            db.execSQL("DROP TABLE IF EXISTS " + TABLE_TEMPLATES);
            onCreate(db);
        }
    }
}