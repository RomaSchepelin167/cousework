package com.example.scheduleapp;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.widget.Toast;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class BackupHelper {
    private Context context;
    private DBHelper dbHelper;

    public BackupHelper(Context context) {
        this.context = context;
        this.dbHelper = new DBHelper(context);
    }

    public boolean exportData() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM subjects ORDER BY day, start_time", null);

        JSONArray jsonArray = new JSONArray();

        while (cursor.moveToNext()) {
            try {
                JSONObject jsonObject = new JSONObject();
                jsonObject.put("name", cursor.getString(1));
                jsonObject.put("teacher", cursor.getString(2));
                jsonObject.put("room", cursor.getString(3));
                jsonObject.put("day", cursor.getString(4));
                jsonObject.put("start_time", cursor.getString(5));
                jsonObject.put("end_time", cursor.getString(6));
                jsonArray.put(jsonObject);
            } catch (JSONException e) {
                e.printStackTrace();
            }
        }
        cursor.close();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault());
        String fileName = "schedule_backup_" + sdf.format(new Date()) + ".json";

        File backupFile = new File(context.getExternalFilesDir(null), fileName);

        try {
            FileWriter writer = new FileWriter(backupFile);
            writer.write(jsonArray.toString(4));
            writer.close();
            return true;
        } catch (IOException | JSONException e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean importData(String fileName) {
        try {
            File file = new File(context.getExternalFilesDir(null), fileName);
            if (!file.exists()) return false;

            BufferedReader reader = new BufferedReader(new FileReader(file));
            StringBuilder jsonString = new StringBuilder();
            String line;
            while ((line = reader.readLine()) != null) {
                jsonString.append(line);
            }
            reader.close();

            JSONArray jsonArray = new JSONArray(jsonString.toString());

            SQLiteDatabase db = dbHelper.getWritableDatabase();
            db.beginTransaction();

            try {
                db.delete("subjects", null, null);

                for (int i = 0; i < jsonArray.length(); i++) {
                    JSONObject obj = jsonArray.getJSONObject(i);

                    ContentValues values = new ContentValues();
                    values.put("name", obj.getString("name"));
                    values.put("teacher", obj.optString("teacher", ""));
                    values.put("room", obj.optString("room", ""));
                    values.put("day", obj.getString("day"));
                    values.put("start_time", obj.getString("start_time"));
                    values.put("end_time", obj.getString("end_time"));

                    db.insert("subjects", null, values);
                }

                db.setTransactionSuccessful();
                return true;
            } finally {
                db.endTransaction();
            }

        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public String[] getBackupFiles() {
        File[] files = context.getExternalFilesDir(null).listFiles((dir, name) ->
                name.startsWith("schedule_backup_") && name.endsWith(".json"));

        if (files == null || files.length == 0) {
            return new String[0];
        }

        String[] fileNames = new String[files.length];
        for (int i = 0; i < files.length; i++) {
            fileNames[i] = files[i].getName();
        }
        return fileNames;
    }
}