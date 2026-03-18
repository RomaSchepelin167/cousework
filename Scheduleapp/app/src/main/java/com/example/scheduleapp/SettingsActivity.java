package com.example.scheduleapp;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.widget.Button;
import android.widget.Switch;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.appcompat.widget.Toolbar;

public class SettingsActivity extends AppCompatActivity {
    private Switch themeSwitch, notificationSwitch;
    private Button exportButton, importButton, clearButton;
    private SharedPreferences prefs;
    private DBHelper dbHelper;
    private BackupHelper backupHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);

        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Настройки");
        }

        toolbar.setNavigationOnClickListener(v -> finish());

        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        dbHelper = new DBHelper(this);
        backupHelper = new BackupHelper(this);

        initViews();
        loadSettings();
        setupListeners();
    }

    private void initViews() {
        themeSwitch = findViewById(R.id.themeSwitch);
        notificationSwitch = findViewById(R.id.notificationSwitch);
        exportButton = findViewById(R.id.exportButton);
        importButton = findViewById(R.id.importButton);
        clearButton = findViewById(R.id.clearButton);
    }

    private void loadSettings() {
        themeSwitch.setChecked(prefs.getBoolean("dark_theme", false));
        notificationSwitch.setChecked(prefs.getBoolean("notifications", true));
    }

    private void setupListeners() {
        themeSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("dark_theme", isChecked).apply();
            AppCompatDelegate.setDefaultNightMode(
                    isChecked ? AppCompatDelegate.MODE_NIGHT_YES : AppCompatDelegate.MODE_NIGHT_NO);
            recreate();
        });

        notificationSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            prefs.edit().putBoolean("notifications", isChecked).apply();
        });

        exportButton.setOnClickListener(v -> exportBackup());
        importButton.setOnClickListener(v -> showBackupFiles());
        clearButton.setOnClickListener(v -> clearAllData());
    }

    private void exportBackup() {
        boolean success = backupHelper.exportData();
        if (success) {
            Toast.makeText(this, "✅ Резервная копия сохранена", Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "❌ Ошибка при сохранении", Toast.LENGTH_SHORT).show();
        }
    }

    private void showBackupFiles() {
        String[] files = backupHelper.getBackupFiles();

        if (files.length == 0) {
            Toast.makeText(this, "❌ Нет файлов для восстановления", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Выберите файл")
                .setItems(files, (dialog, which) -> {
                    confirmRestore(files[which]);
                })
                .setNegativeButton("Отмена", null)
                .show();
    }

    private void confirmRestore(String fileName) {
        new AlertDialog.Builder(this)
                .setTitle("Восстановление")
                .setMessage("Текущее расписание будет заменено. Продолжить?")
                .setPositiveButton("Да", (d, w) -> {
                    boolean success = backupHelper.importData(fileName);
                    if (success) {
                        Toast.makeText(this, "✅ Расписание восстановлено", Toast.LENGTH_LONG).show();
                    } else {
                        Toast.makeText(this, "❌ Ошибка при восстановлении", Toast.LENGTH_SHORT).show();
                    }
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void clearAllData() {
        new AlertDialog.Builder(this)
                .setTitle("Очистка")
                .setMessage("Удалить ВСЕ предметы из расписания?")
                .setPositiveButton("Да", (d, w) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    int deleted = db.delete("subjects", null, null);
                    Toast.makeText(this, "✅ Удалено " + deleted + " предметов", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    @Override
    public boolean onOptionsItemSelected(android.view.MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}