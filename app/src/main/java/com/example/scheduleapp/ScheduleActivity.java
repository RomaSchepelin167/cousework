package com.example.scheduleapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.MenuItem;
import android.view.View;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import java.util.ArrayList;

public class ScheduleActivity extends AppCompatActivity {
    private MaterialToolbar toolbar;
    private RecyclerView recyclerView;
    private TextInputEditText searchInput;
    private TextView resultCount;
    private MaterialButton addButton;  // Объявляем кнопку
    private DBHelper dbHelper;
    private String selectedDay;
    private ArrayList<Subject> subjectList;
    private ArrayList<Subject> filteredList;
    private SubjectAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_schedule);

        selectedDay = getIntent().getStringExtra("day");
        if (selectedDay == null) {
            selectedDay = "Понедельник";
        }

        dbHelper = new DBHelper(this);
        initViews();
        setupRecyclerView();
        loadData();
        setupSearch();
        setupAddButton();  // Настраиваем кнопку

        findViewById(R.id.searchLayout).setOnClickListener(v -> searchInput.requestFocus());
    }

    private void initViews() {
        toolbar = findViewById(R.id.toolbar);
        recyclerView = findViewById(R.id.recyclerView);
        searchInput = findViewById(R.id.searchInput);
        resultCount = findViewById(R.id.resultCount);
        addButton = findViewById(R.id.addButton);  // Находим кнопку

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(selectedDay);
        }
    }

    private void setupAddButton() {
        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(ScheduleActivity.this, AddEditSubjectActivity.class);
            intent.putExtra("day", selectedDay);
            startActivity(intent);
        });
    }

    private void setupRecyclerView() {
        subjectList = new ArrayList<>();
        filteredList = new ArrayList<>();
        adapter = new SubjectAdapter(filteredList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        adapter.setOnItemClickListener(subject -> {
            Intent intent = new Intent(ScheduleActivity.this, AddEditSubjectActivity.class);
            intent.putExtra("subject_id", subject.getId());
            intent.putExtra("day", subject.getDay());
            intent.putExtra("name", subject.getName());
            intent.putExtra("teacher", subject.getTeacher());
            intent.putExtra("room", subject.getRoom());
            intent.putExtra("start", subject.getStartTime());
            intent.putExtra("end", subject.getEndTime());
            startActivity(intent);
        });

        adapter.setOnItemLongClickListener(subject -> {
            new AlertDialog.Builder(ScheduleActivity.this)
                    .setTitle("Удаление")
                    .setMessage("Удалить \"" + subject.getName() + "\"?")
                    .setPositiveButton("Да", (d, w) -> {
                        SQLiteDatabase db = dbHelper.getWritableDatabase();
                        db.delete("subjects", "id=?", new String[]{String.valueOf(subject.getId())});
                        loadData();
                        searchInput.setText("");
                    })
                    .setNegativeButton("Нет", null)
                    .show();
        });
    }

    private void setupSearch() {
        searchInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterSubjects(s.toString());
            }

            @Override
            public void afterTextChanged(Editable s) {}
        });
    }

    private void filterSubjects(String query) {
        filteredList.clear();

        if (query.isEmpty()) {
            filteredList.addAll(subjectList);
            resultCount.setVisibility(View.GONE);
        } else {
            String lowerQuery = query.toLowerCase().trim();
            for (Subject subject : subjectList) {
                boolean matchName = subject.getName().toLowerCase().contains(lowerQuery);
                boolean matchTeacher = subject.getTeacher() != null &&
                        subject.getTeacher().toLowerCase().contains(lowerQuery);
                boolean matchRoom = subject.getRoom() != null &&
                        subject.getRoom().toLowerCase().contains(lowerQuery);
                boolean matchTime = subject.getStartTime().contains(lowerQuery) ||
                        subject.getEndTime().contains(lowerQuery);

                if (matchName || matchTeacher || matchRoom || matchTime) {
                    filteredList.add(subject);
                }
            }

            if (!filteredList.isEmpty()) {
                resultCount.setVisibility(View.VISIBLE);
                resultCount.setText("Найдено: " + filteredList.size());
            } else {
                resultCount.setVisibility(View.VISIBLE);
                resultCount.setText("Ничего не найдено");
            }
        }

        adapter.notifyDataSetChanged();
    }

    private void loadData() {
        subjectList.clear();

        SQLiteDatabase db = dbHelper.getReadableDatabase();
        Cursor cursor = db.rawQuery("SELECT * FROM subjects WHERE day=? ORDER BY start_time",
                new String[]{selectedDay});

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
            subjectList.add(subject);
        }
        cursor.close();

        filterSubjects(searchInput.getText().toString());
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        if (item.getItemId() == android.R.id.home) {
            finish();
            return true;
        }
        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadData();
    }
}