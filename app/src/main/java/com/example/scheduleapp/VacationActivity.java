package com.example.scheduleapp;

import android.app.AlarmManager;
import android.app.DatePickerDialog;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.DatePicker;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class VacationActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private TextView startDateText, endDateText;
    private Button startDateBtn, endDateBtn, saveBtn;
    private Switch vacationSwitch;
    private SharedPreferences prefs;
    private Calendar startCalendar = Calendar.getInstance();
    private Calendar endCalendar = Calendar.getInstance();
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());
    private DBHelper dbHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vacation);

        dbHelper = new DBHelper(this);
        prefs = getSharedPreferences("settings", MODE_PRIVATE);

        toolbar = findViewById(R.id.toolbar);
        startDateText = findViewById(R.id.startDateText);
        endDateText = findViewById(R.id.endDateText);
        startDateBtn = findViewById(R.id.startDateBtn);
        endDateBtn = findViewById(R.id.endDateBtn);
        saveBtn = findViewById(R.id.saveBtn);
        vacationSwitch = findViewById(R.id.vacationSwitch);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Каникулы");
        }

        loadSavedSettings();

        startDateBtn.setOnClickListener(v -> showDatePickerDialog(true));
        endDateBtn.setOnClickListener(v -> showDatePickerDialog(false));
        saveBtn.setOnClickListener(v -> saveVacationSettings());
    }

    private void loadSavedSettings() {
        boolean vacationMode = prefs.getBoolean("vacation_mode", false);
        String startDate = prefs.getString("vacation_start", "");
        String endDate = prefs.getString("vacation_end", "");

        vacationSwitch.setChecked(vacationMode);

        if (!startDate.isEmpty()) {
            try {
                java.util.Date date = dateFormat.parse(startDate);
                startCalendar.setTime(date);
                startDateText.setText(startDate);
            } catch (Exception e) {
                setDefaultDates();
            }
        } else {
            setDefaultDates();
        }

        if (!endDate.isEmpty()) {
            try {
                java.util.Date date = dateFormat.parse(endDate);
                endCalendar.setTime(date);
                endDateText.setText(endDate);
            } catch (Exception e) {
                setDefaultDates();
            }
        } else {
            setDefaultDates();
        }
    }

    private void setDefaultDates() {
        startCalendar = Calendar.getInstance();
        startCalendar.add(Calendar.DAY_OF_YEAR, 7);
        endCalendar = Calendar.getInstance();
        endCalendar.add(Calendar.DAY_OF_YEAR, 14);
        updateDateTexts();
    }

    private void showDatePickerDialog(final boolean isStart) {
        Calendar calendar = isStart ? startCalendar : endCalendar;

        DatePickerDialog datePickerDialog = new DatePickerDialog(
                this,
                new DatePickerDialog.OnDateSetListener() {
                    @Override
                    public void onDateSet(DatePicker view, int year, int month, int dayOfMonth) {
                        if (isStart) {
                            startCalendar.set(year, month, dayOfMonth);
                        } else {
                            endCalendar.set(year, month, dayOfMonth);
                        }
                        updateDateTexts();
                    }
                },
                calendar.get(Calendar.YEAR),
                calendar.get(Calendar.MONTH),
                calendar.get(Calendar.DAY_OF_MONTH)
        );
        datePickerDialog.show();
    }

    private void updateDateTexts() {
        startDateText.setText(dateFormat.format(startCalendar.getTime()));
        endDateText.setText(dateFormat.format(endCalendar.getTime()));
    }

    private void saveVacationSettings() {
        String startDate = dateFormat.format(startCalendar.getTime());
        String endDate = dateFormat.format(endCalendar.getTime());

        SharedPreferences.Editor editor = prefs.edit();
        editor.putBoolean("vacation_mode", vacationSwitch.isChecked());
        editor.putString("vacation_start", startDate);
        editor.putString("vacation_end", endDate);
        editor.apply();

        // Запускаем обработку уведомлений в фоне
        new ProcessNotificationsTask().execute(vacationSwitch.isChecked(), startDate, endDate);
    }

    // AsyncTask для фоновой обработки уведомлений
    private class ProcessNotificationsTask extends AsyncTask<Object, Void, String> {

        @Override
        protected void onPreExecute() {
            super.onPreExecute();
            saveBtn.setEnabled(false);
            saveBtn.setText("Обработка...");
        }

        @Override
        protected String doInBackground(Object... params) {
            boolean isVacation = (boolean) params[0];
            String startDate = (String) params[1];
            String endDate = (String) params[2];

            if (isVacation) {
                cancelAllNotifications();
                return "✅ Каникулы: " + startDate + " - " + endDate;
            }
            return "✅ Каникулы выключены";
        }

        @Override
        protected void onPostExecute(String result) {
            super.onPostExecute(result);
            saveBtn.setEnabled(true);
            saveBtn.setText("СОХРАНИТЬ");
            Toast.makeText(VacationActivity.this, result, Toast.LENGTH_SHORT).show();
            finish();
        }
    }

    private void cancelAllNotifications() {
        AlarmManager alarmManager = (AlarmManager) getSystemService(Context.ALARM_SERVICE);
        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT id FROM subjects", null);

        while (cursor.moveToNext()) {
            int id = cursor.getInt(0);
            Intent intent = new Intent(VacationActivity.this, NotificationReceiver.class);
            PendingIntent pendingIntent = PendingIntent.getBroadcast(
                    VacationActivity.this,
                    id,
                    intent,
                    PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE
            );
            alarmManager.cancel(pendingIntent);
        }
        cursor.close();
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