package com.example.scheduleapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import java.util.Calendar;

public class AddEditSubjectActivity extends AppCompatActivity {
    private EditText nameInput, teacherInput, roomInput, startInput, endInput;
    private Button saveButton, deleteButton, cancelButton;
    private DBHelper dbHelper;
    private String day;
    private int subjectId = -1;
    private boolean dataChanged = false;
    private SharedPreferences prefs;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_add_edit);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
        }

        prefs = getSharedPreferences("settings", MODE_PRIVATE);
        dbHelper = new DBHelper(this);
        initViews();
        checkEditMode();
        setupTextChangeListeners();

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS)
                    != android.content.pm.PackageManager.PERMISSION_GRANTED) {
                requestPermissions(new String[]{android.Manifest.permission.POST_NOTIFICATIONS}, 100);
            }
        }
    }

    private void initViews() {
        nameInput = findViewById(R.id.name);
        teacherInput = findViewById(R.id.teacher);
        roomInput = findViewById(R.id.room);
        startInput = findViewById(R.id.start);
        endInput = findViewById(R.id.end);
        saveButton = findViewById(R.id.saveButton);
        deleteButton = findViewById(R.id.deleteButton);
        cancelButton = findViewById(R.id.cancelButton);

        day = getIntent().getStringExtra("day");
    }

    private void setupTextChangeListeners() {
        View.OnFocusChangeListener listener = (v, hasFocus) -> {
            if (!hasFocus) dataChanged = true;
        };

        nameInput.setOnFocusChangeListener(listener);
        teacherInput.setOnFocusChangeListener(listener);
        roomInput.setOnFocusChangeListener(listener);
        startInput.setOnFocusChangeListener(listener);
        endInput.setOnFocusChangeListener(listener);
    }

    private void checkEditMode() {
        subjectId = getIntent().getIntExtra("subject_id", -1);

        if (subjectId != -1) {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Редактировать предмет");
            }
            loadSubjectData();
            deleteButton.setVisibility(View.VISIBLE);
            deleteButton.setOnClickListener(v -> deleteSubject());
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Новый предмет");
            }
            deleteButton.setVisibility(View.GONE);
        }

        saveButton.setOnClickListener(v -> saveSubject());
        cancelButton.setOnClickListener(v -> onBackPressed());
    }

    private void loadSubjectData() {
        nameInput.setText(getIntent().getStringExtra("name"));
        teacherInput.setText(getIntent().getStringExtra("teacher"));
        roomInput.setText(getIntent().getStringExtra("room"));
        startInput.setText(getIntent().getStringExtra("start"));
        endInput.setText(getIntent().getStringExtra("end"));
    }

    private void saveSubject() {
        String name = nameInput.getText().toString().trim();
        String teacher = teacherInput.getText().toString().trim();
        String room = roomInput.getText().toString().trim();
        String start = startInput.getText().toString().trim();
        String end = endInput.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Введите название", Toast.LENGTH_SHORT).show();
            return;
        }

        if (start.isEmpty()) {
            Toast.makeText(this, "Введите время начала", Toast.LENGTH_SHORT).show();
            return;
        }

        if (end.isEmpty()) {
            Toast.makeText(this, "Введите время окончания", Toast.LENGTH_SHORT).show();
            return;
        }

        if (!start.contains(":")) {
            if (start.length() == 3) start = "0" + start;
            if (start.length() == 4) {
                start = start.substring(0, 2) + ":" + start.substring(2);
            }
        }

        if (!end.contains(":")) {
            if (end.length() == 3) end = "0" + end;
            if (end.length() == 4) {
                end = end.substring(0, 2) + ":" + end.substring(2);
            }
        }

        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("name", name);
        values.put("teacher", teacher);
        values.put("room", room);
        values.put("day", day);
        values.put("start_time", start);
        values.put("end_time", end);

        long result;
        if (subjectId == -1) {
            result = db.insert("subjects", null, values);
            if (result != -1) {
                subjectId = (int) result;
                if (prefs.getBoolean("notifications", true)) {
                    scheduleNotification(name, teacher, room, start, day);
                }
                Toast.makeText(this, "✅ Предмет добавлен", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "❌ Ошибка при добавлении", Toast.LENGTH_SHORT).show();
            }
        } else {
            result = db.update("subjects", values, "id=?", new String[]{String.valueOf(subjectId)});
            if (result > 0) {
                if (prefs.getBoolean("notifications", true)) {
                    scheduleNotification(name, teacher, room, start, day);
                }
                Toast.makeText(this, "✅ Предмет обновлен", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "❌ Ошибка при обновлении", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void scheduleNotification(String name, String teacher, String room, String time, String day) {
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
                    Intent intent = new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM);
                    startActivity(intent);
                    return;
                }
            }

            String[] timeParts = time.split(":");
            int hour = Integer.parseInt(timeParts[0]);
            int minute = Integer.parseInt(timeParts[1]);

            Calendar calendar = Calendar.getInstance();
            calendar.set(Calendar.HOUR_OF_DAY, hour);
            calendar.set(Calendar.MINUTE, minute);
            calendar.set(Calendar.SECOND, 0);

            calendar.add(Calendar.MINUTE, -10);

            if (calendar.getTimeInMillis() < System.currentTimeMillis()) {
                calendar.add(Calendar.DAY_OF_YEAR, 1);
            }

            Intent intent = new Intent(this, NotificationReceiver.class);
            intent.putExtra("subject_name", name);
            intent.putExtra("subject_time", time);
            intent.putExtra("subject_room", room);
            intent.putExtra("subject_teacher", teacher);

            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    this,
                    subjectId,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                alarmManager.setExactAndAllowWhileIdle(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            } else {
                alarmManager.setExact(
                        AlarmManager.RTC_WAKEUP,
                        calendar.getTimeInMillis(),
                        pendingIntent
                );
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void deleteSubject() {
        new AlertDialog.Builder(this)
                .setTitle("Удаление")
                .setMessage("Удалить предмет?")
                .setPositiveButton("Да", (d, w) -> {
                    cancelNotification();
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    db.delete("subjects", "id=?", new String[]{String.valueOf(subjectId)});
                    Toast.makeText(this, "🗑 Предмет удален", Toast.LENGTH_SHORT).show();
                    setResult(RESULT_OK);
                    finish();
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void cancelNotification() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        Intent intent = new Intent(this, NotificationReceiver.class);
        PendingIntent pendingIntent = PendingIntent.getBroadcast(
                this,
                subjectId,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
        );
        alarmManager.cancel(pendingIntent);
    }

    @Override
    public void onBackPressed() {
        if (dataChanged) {
            new AlertDialog.Builder(this)
                    .setTitle("Отмена")
                    .setMessage("Отменить добавление?")
                    .setPositiveButton("Да", (dialog, which) -> finish())
                    .setNegativeButton("Нет", null)
                    .show();
        } else {
            finish();
        }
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