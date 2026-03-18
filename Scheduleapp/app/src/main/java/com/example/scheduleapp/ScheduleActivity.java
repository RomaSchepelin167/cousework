package com.example.scheduleapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.os.Bundle;
import android.view.MenuItem;
import android.view.View;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.android.material.button.MaterialButton;
import java.util.ArrayList;

public class ScheduleActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private RecyclerView recyclerView;  // Изменили с subjectsList на recyclerView
    private MaterialButton addButton;
    private DBHelper dbHelper;
    private String selectedDay;
    private ArrayList<Subject> subjectList;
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

        toolbar = findViewById(R.id.toolbar);
        recyclerView = findViewById(R.id.recyclerView);  // Здесь был subjectsList, теперь recyclerView
        addButton = findViewById(R.id.addButton);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle(selectedDay);
        }

        subjectList = new ArrayList<>();
        adapter = new SubjectAdapter(subjectList);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        recyclerView.setAdapter(adapter);

        // Клик для редактирования
        adapter.setOnItemClickListener(new SubjectAdapter.OnItemClickListener() {
            @Override
            public void onItemClick(Subject subject) {
                Intent intent = new Intent(ScheduleActivity.this, AddEditSubjectActivity.class);
                intent.putExtra("subject_id", subject.getId());
                intent.putExtra("day", subject.getDay());
                intent.putExtra("name", subject.getName());
                intent.putExtra("teacher", subject.getTeacher());
                intent.putExtra("room", subject.getRoom());
                intent.putExtra("start", subject.getStartTime());
                intent.putExtra("end", subject.getEndTime());
                startActivity(intent);
            }
        });

        // Долгий клик для удаления
        adapter.setOnItemLongClickListener(new SubjectAdapter.OnItemLongClickListener() {
            @Override
            public void onItemLongClick(Subject subject) {
                new AlertDialog.Builder(ScheduleActivity.this)
                        .setTitle("Удаление")
                        .setMessage("Удалить \"" + subject.getName() + "\"?")
                        .setPositiveButton("Да", (d, w) -> {
                            SQLiteDatabase db = dbHelper.getWritableDatabase();
                            db.delete("subjects", "id=?", new String[]{String.valueOf(subject.getId())});
                            loadData();
                            Toast.makeText(ScheduleActivity.this, "🗑 Удалено", Toast.LENGTH_SHORT).show();
                        })
                        .setNegativeButton("Нет", null)
                        .show();
            }
        });

        loadData();

        addButton.setOnClickListener(v -> {
            Intent intent = new Intent(ScheduleActivity.this, AddEditSubjectActivity.class);
            intent.putExtra("day", selectedDay);
            startActivity(intent);
        });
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

        adapter.notifyDataSetChanged();
        Toast.makeText(this, "Загружено: " + subjectList.size(), Toast.LENGTH_SHORT).show();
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