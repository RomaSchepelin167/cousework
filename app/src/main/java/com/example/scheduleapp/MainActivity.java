package com.example.scheduleapp;

import android.content.Intent;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.Menu;
import android.view.MenuItem;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ListView;
import android.widget.TextView;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {
    private String[] days;
    private DBHelper dbHelper;
    private ArrayList<DayItem> dayItems;
    private ListView listView;
    private DayAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        days = new String[]{
                getString(R.string.monday),
                getString(R.string.tuesday),
                getString(R.string.wednesday),
                getString(R.string.thursday),
                getString(R.string.friday),
                getString(R.string.saturday)
        };

        dbHelper = new DBHelper(this);

        Toolbar toolbar = findViewById(R.id.toolbar);
        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setTitle(R.string.app_name);
        }

        listView = findViewById(R.id.daysList);
        setupAdapter();
        updateDayList();

        listView.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(MainActivity.this, ScheduleActivity.class);
            intent.putExtra("day", days[position]);
            startActivity(intent);
        });
    }

    private void setupAdapter() {
        dayItems = new ArrayList<>();
        adapter = new DayAdapter(dayItems);
        listView.setAdapter(adapter);
    }

    private void updateDayList() {
        dayItems.clear();
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        for (String day : days) {
            Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM subjects WHERE day=?", new String[]{day});
            int count = 0;
            if (cursor.moveToFirst()) {
                count = cursor.getInt(0);
            }
            cursor.close();

            dayItems.add(new DayItem(day, count));
        }
        adapter.notifyDataSetChanged();
    }

    private String getRussianWord(int count) {
        if (count % 10 == 1 && count % 100 != 11) return "пара";
        if (count % 10 >= 2 && count % 10 <= 4 && (count % 100 < 10 || count % 100 >= 20)) return "пары";
        return "пар";
    }

    @Override
    public boolean onCreateOptionsMenu(Menu menu) {
        getMenuInflater().inflate(R.menu.main_menu, menu);
        return true;
    }

    @Override
    public boolean onOptionsItemSelected(@NonNull MenuItem item) {
        int id = item.getItemId();

        if (id == R.id.action_settings) {
            startActivity(new Intent(this, SettingsActivity.class));
            return true;
        } else if (id == R.id.action_statistics) {
            startActivity(new Intent(this, StatisticsActivity.class));
            return true;
        } else if (id == R.id.action_calendar) {
            startActivity(new Intent(this, CalendarActivity.class));
            return true;
        } else if (id == R.id.action_vacation) {
            startActivity(new Intent(this, VacationActivity.class));
            return true;
        }

        return super.onOptionsItemSelected(item);
    }

    @Override
    protected void onResume() {
        super.onResume();
        updateDayList();
    }

    private static class DayItem {
        String name;
        int count;
        DayItem(String name, int count) {
            this.name = name;
            this.count = count;
        }
    }

    private class DayAdapter extends BaseAdapter {
        private ArrayList<DayItem> items;

        DayAdapter(ArrayList<DayItem> items) {
            this.items = items;
        }

        @Override
        public int getCount() {
            return items.size();
        }

        @Override
        public Object getItem(int position) {
            return items.get(position);
        }

        @Override
        public long getItemId(int position) {
            return position;
        }

        @Override
        public View getView(int position, View convertView, ViewGroup parent) {
            if (convertView == null) {
                convertView = LayoutInflater.from(MainActivity.this)
                        .inflate(R.layout.item_day_card, parent, false);
            }

            DayItem item = items.get(position);

            CardView cardView = convertView.findViewById(R.id.cardView);
            TextView dayName = convertView.findViewById(R.id.dayName);
            TextView pairCount = convertView.findViewById(R.id.pairCount);

            dayName.setText(item.name);

            if (item.count > 0) {
                pairCount.setVisibility(View.VISIBLE);
                pairCount.setText(item.count + " " + getRussianWord(item.count));
                pairCount.setTypeface(null, Typeface.BOLD);
                pairCount.setTextSize(16);
            } else {
                pairCount.setVisibility(View.GONE);
            }

            int[] colors = {
                    0xFFE3F2FD, 0xFFF3E5F5, 0xFFE8F5E8,
                    0xFFFFF3E0, 0xFFE0F2F1, 0xFFFCE4EC
            };
            cardView.setCardBackgroundColor(colors[position % colors.length]);

            return convertView;
        }
    }
}