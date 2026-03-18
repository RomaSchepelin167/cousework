package com.example.scheduleapp;

import android.app.AlarmManager;
import android.app.PendingIntent;
import android.content.ContentValues;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.List;

public class AddEditSubjectActivity extends AppCompatActivity {
    private EditText nameInput, teacherInput, roomInput, startInput, endInput;
    private Button saveButton, deleteButton, cancelButton, saveAsTemplateButton;
    private Spinner templateSpinner;
    private LinearLayout templateSection;
    private DBHelper dbHelper;
    private String day;
    private int subjectId = -1;
    private boolean dataChanged = false;
    private SharedPreferences prefs;
    private List<Template> templates;
    private ArrayAdapter<String> templateAdapter;
    private List<String> templateNames;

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
        templates = new ArrayList<>();
        templateNames = new ArrayList<>();

        initViews();
        loadTemplates();
        setupAutoTimeFormat();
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
        saveAsTemplateButton = findViewById(R.id.saveAsTemplateButton);
        templateSpinner = findViewById(R.id.templateSpinner);
        templateSection = findViewById(R.id.templateSection);

        day = getIntent().getStringExtra("day");

        cancelButton.setOnClickListener(v -> onBackPressed());
        saveButton.setOnClickListener(v -> saveSubject());
        deleteButton.setOnClickListener(v -> deleteSubject());
        saveAsTemplateButton.setOnClickListener(v -> saveAsTemplate());
    }

    private void loadTemplates() {
        templates.clear();
        templateNames.clear();
        templateNames.add("📋 Выберите шаблон...");

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM " + DBHelper.TABLE_TEMPLATES + " ORDER BY use_count DESC", null);

        while (cursor.moveToNext()) {
            Template template = new Template(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getInt(4),
                    cursor.getInt(5)
            );
            templates.add(template);
            templateNames.add("📚 " + template.getName() + " (" + template.getTeacher() + ")");
        }
        cursor.close();

        templateAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, templateNames);
        templateAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        templateSpinner.setAdapter(templateAdapter);

        templateSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position > 0 && position - 1 < templates.size()) {
                    applyTemplate(templates.get(position - 1));
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Показываем секцию только если есть шаблоны
        if (templates.isEmpty()) {
            templateSection.setVisibility(View.GONE);
        } else {
            templateSection.setVisibility(View.VISIBLE);
        }
    }

    private void applyTemplate(Template template) {
        nameInput.setText(template.getName());
        teacherInput.setText(template.getTeacher());
        roomInput.setText(template.getRoom());
        dataChanged = true;

        // Увеличиваем счетчик использования
        SQLiteDatabase db = dbHelper.getWritableDatabase();
        ContentValues values = new ContentValues();
        values.put("use_count", template.getUseCount() + 1);
        db.update(DBHelper.TABLE_TEMPLATES, values, "id=?", new String[]{String.valueOf(template.getId())});

        Toast.makeText(this, "✅ Шаблон применен", Toast.LENGTH_SHORT).show();
    }

    private void saveAsTemplate() {
        String name = nameInput.getText().toString().trim();
        String teacher = teacherInput.getText().toString().trim();
        String room = roomInput.getText().toString().trim();

        if (name.isEmpty()) {
            Toast.makeText(this, "Введите название предмета", Toast.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Сохранить шаблон")
                .setMessage("Сохранить \"" + name + "\" в шаблоны?")
                .setPositiveButton("Да", (dialog, which) -> {
                    SQLiteDatabase db = dbHelper.getWritableDatabase();
                    ContentValues values = new ContentValues();
                    values.put("name", name);
                    values.put("teacher", teacher);
                    values.put("room", room);
                    values.put("color", -1);
                    values.put("use_count", 0);

                    long result = db.insert(DBHelper.TABLE_TEMPLATES, null, values);
                    if (result != -1) {
                        Toast.makeText(this, "✅ Шаблон сохранен", Toast.LENGTH_SHORT).show();
                        loadTemplates(); // Перезагружаем список шаблонов
                    }
                })
                .setNegativeButton("Нет", null)
                .show();
    }

    private void setupAutoTimeFormat() {
        startInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                formatTimeField(startInput);
            }
        });

        endInput.setOnFocusChangeListener((v, hasFocus) -> {
            if (!hasFocus) {
                formatTimeField(endInput);
            }
        });

        startInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                formatTimeField(startInput);
                startInput.clearFocus();
                return true;
            }
            return false;
        });

        endInput.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_DONE) {
                formatTimeField(endInput);
                endInput.clearFocus();
                return true;
            }
            return false;
        });
    }

    private void formatTimeField(EditText field) {
        String text = field.getText().toString().trim();
        if (text.isEmpty()) return;

        if (text.contains(":")) return;

        String digits = text.replaceAll("[^0-9]", "");

        if (digits.length() == 3) {
            field.setText("0" + digits.charAt(0) + ":" + digits.substring(1));
        } else if (digits.length() == 4) {
            field.setText(digits.substring(0, 2) + ":" + digits.substring(2));
        } else if (digits.length() == 2) {
            field.setText(digits + ":00");
        } else if (digits.length() == 1) {
            field.setText("0" + digits + ":00");
        }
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
                getSupportActionBar().setTitle("Редактировать");
            }
            loadSubjectData();
            deleteButton.setVisibility(View.VISIBLE);
        } else {
            if (getSupportActionBar() != null) {
                getSupportActionBar().setTitle("Новый предмет");
            }
            deleteButton.setVisibility(View.GONE);
        }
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

        if (!start.contains(":")) {
            String digits = start.replaceAll("[^0-9]", "");
            if (digits.length() == 3) start = "0" + digits.charAt(0) + ":" + digits.substring(1);
            else if (digits.length() == 4) start = digits.substring(0, 2) + ":" + digits.substring(2);
            else if (digits.length() == 2) start = digits + ":00";
            else if (digits.length() == 1) start = "0" + digits + ":00";
        }

        if (!end.contains(":")) {
            String digits = end.replaceAll("[^0-9]", "");
            if (digits.length() == 3) end = "0" + digits.charAt(0) + ":" + digits.substring(1);
            else if (digits.length() == 4) end = digits.substring(0, 2) + ":" + digits.substring(2);
            else if (digits.length() == 2) end = digits + ":00";
            else if (digits.length() == 1) end = "0" + digits + ":00";
        }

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
            result = db.insert(DBHelper.TABLE_SUBJECTS, null, values);
            if (result != -1) {
                subjectId = (int) result;
                if (prefs.getBoolean("notifications", true)) {
                    scheduleNotification(name, teacher, room, start);
                }
                Toast.makeText(this, "✅ Предмет добавлен", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "❌ Ошибка при добавлении", Toast.LENGTH_SHORT).show();
            }
        } else {
            result = db.update(DBHelper.TABLE_SUBJECTS, values, "id=?", new String[]{String.valueOf(subjectId)});
            if (result > 0) {
                if (prefs.getBoolean("notifications", true)) {
                    scheduleNotification(name, teacher, room, start);
                }
                Toast.makeText(this, "✅ Предмет обновлен", Toast.LENGTH_SHORT).show();
                setResult(RESULT_OK);
                finish();
            } else {
                Toast.makeText(this, "❌ Ошибка при обновлении", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void scheduleNotification(String name, String teacher, String room, String time) {
        try {
            AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                if (!alarmManager.canScheduleExactAlarms()) {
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

            alarmManager.setExactAndAllowWhileIdle(
                    AlarmManager.RTC_WAKEUP,
                    calendar.getTimeInMillis(),
                    pendingIntent
            );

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
                    db.delete(DBHelper.TABLE_SUBJECTS, "id=?", new String[]{String.valueOf(subjectId)});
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