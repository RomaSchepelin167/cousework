package com.example.scheduleapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.CalendarView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Locale;

public class CalendarActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private CalendarView calendarView;
    private RecyclerView subjectsList;
    private TextView emptyView;
    private DBHelper dbHelper;
    private ArrayList<Subject> subjectList;
    private CalendarSubjectAdapter adapter;
    private SimpleDateFormat dateFormat = new SimpleDateFormat("dd.MM.yyyy", Locale.getDefault());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_calendar);

        dbHelper = new DBHelper(this);

        toolbar = findViewById(R.id.toolbar);
        calendarView = findViewById(R.id.calendarView);
        subjectsList = findViewById(R.id.subjectsList);
        emptyView = findViewById(R.id.emptyView);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Календарь");
        }

        setupRecyclerView();

        // Получаем текущую дату
        long currentDate = calendarView.getDate();
        loadSubjectsForDate(currentDate);

        calendarView.setOnDateChangeListener(new CalendarView.OnDateChangeListener() {
            @Override
            public void onSelectedDayChange(@NonNull CalendarView view, int year, int month, int dayOfMonth) {
                Calendar calendar = Calendar.getInstance();
                calendar.set(year, month, dayOfMonth);
                loadSubjectsForDate(calendar.getTimeInMillis());
            }
        });
    }

    private void setupRecyclerView() {
        subjectList = new ArrayList<>();
        adapter = new CalendarSubjectAdapter(subjectList);
        subjectsList.setLayoutManager(new LinearLayoutManager(this));
        subjectsList.setAdapter(adapter);

        adapter.setOnItemClickListener(subject -> {
            Intent intent = new Intent(CalendarActivity.this, AddEditSubjectActivity.class);
            intent.putExtra("subject_id", subject.getId());
            intent.putExtra("day", subject.getDay());
            intent.putExtra("name", subject.getName());
            intent.putExtra("teacher", subject.getTeacher());
            intent.putExtra("room", subject.getRoom());
            intent.putExtra("start", subject.getStartTime());
            intent.putExtra("end", subject.getEndTime());
            startActivity(intent);
        });
    }

    private void loadSubjectsForDate(long dateInMillis) {
        subjectList.clear();

        Calendar selectedCal = Calendar.getInstance();
        selectedCal.setTimeInMillis(dateInMillis);

        String selectedDayOfWeek = getDayOfWeek(selectedCal.get(Calendar.DAY_OF_WEEK));

        SQLiteDatabase db = dbHelper.getReadableDatabase();

        Cursor cursor = db.rawQuery("SELECT * FROM " + DBHelper.TABLE_SUBJECTS + " WHERE is_active=1", null);

        while (cursor.moveToNext()) {
            Subject subject = new Subject(
                    cursor.getInt(0),
                    cursor.getString(1),
                    cursor.getString(2),
                    cursor.getString(3),
                    cursor.getString(4),
                    cursor.getString(5),
                    cursor.getString(6)
            );

            if (subject.getDay().equals(selectedDayOfWeek)) {
                subjectList.add(subject);
            }
        }
        cursor.close();

        adapter.notifyDataSetChanged();

        if (subjectList.isEmpty()) {
            emptyView.setVisibility(View.VISIBLE);
            subjectsList.setVisibility(View.GONE);
        } else {
            emptyView.setVisibility(View.GONE);
            subjectsList.setVisibility(View.VISIBLE);
        }
    }

    private String getDayOfWeek(int calendarDay) {
        switch (calendarDay) {
            case Calendar.MONDAY: return "Понедельник";
            case Calendar.TUESDAY: return "Вторник";
            case Calendar.WEDNESDAY: return "Среда";
            case Calendar.THURSDAY: return "Четверг";
            case Calendar.FRIDAY: return "Пятница";
            case Calendar.SATURDAY: return "Суббота";
            case Calendar.SUNDAY: return "Воскресенье";
            default: return "Понедельник";
        }
    }

    @Override
    public boolean onOptionsItemSelected(MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }
}