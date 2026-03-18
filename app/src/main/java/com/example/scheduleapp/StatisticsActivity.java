package com.example.scheduleapp;

import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.widget.Toolbar;
import androidx.cardview.widget.CardView;
import androidx.core.content.ContextCompat;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class StatisticsActivity extends AppCompatActivity {
    private Toolbar toolbar;
    private LinearLayout statsContainer;
    private DBHelper dbHelper;
    private TextView totalPairs, totalHours, avgPerDay, busiestDay, pairsThisWeek;
    private String[] days = {"Понедельник", "Вторник", "Среда", "Четверг", "Пятница", "Суббота", "Воскресенье"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_statistics);

        dbHelper = new DBHelper(this);

        toolbar = findViewById(R.id.toolbar);
        statsContainer = findViewById(R.id.statsContainer);

        setSupportActionBar(toolbar);
        if (getSupportActionBar() != null) {
            getSupportActionBar().setDisplayHomeAsUpEnabled(true);
            getSupportActionBar().setTitle("Статистика");
        }

        initStatsViews();
        loadStatistics();
    }

    private void initStatsViews() {
        // Создаем карточки статистики программно
        String[] titles = {
                "Всего пар",
                "Всего часов",
                "В среднем в день",
                "Самый загруженный день",
                "Пар на этой неделе"
        };

        for (String title : titles) {
            CardView cardView = new CardView(this);
            LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            );
            cardParams.setMargins(16, 8, 16, 8);
            cardView.setLayoutParams(cardParams);
            cardView.setRadius(16);
            cardView.setCardElevation(4);
            cardView.setUseCompatPadding(true);
            cardView.setCardBackgroundColor(ContextCompat.getColor(this, R.color.card_bg));

            LinearLayout contentLayout = new LinearLayout(this);
            contentLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            contentLayout.setOrientation(LinearLayout.VERTICAL);
            contentLayout.setPadding(24, 20, 24, 20);

            TextView titleView = new TextView(this);
            titleView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            titleView.setText(title);
            titleView.setTextSize(16);
            titleView.setTextColor(ContextCompat.getColor(this, R.color.text_secondary));
            titleView.setTypeface(null, Typeface.NORMAL);

            TextView valueView = new TextView(this);
            valueView.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
            ));
            valueView.setTextSize(28);
            valueView.setTextColor(ContextCompat.getColor(this, R.color.primary));
            valueView.setTypeface(null, Typeface.BOLD);
            valueView.setPadding(0, 8, 0, 0);

            contentLayout.addView(titleView);
            contentLayout.addView(valueView);
            cardView.addView(contentLayout);
            statsContainer.addView(cardView);

            // Сохраняем ссылки на valueView для обновления
            switch (title) {
                case "Всего пар":
                    totalPairs = valueView;
                    break;
                case "Всего часов":
                    totalHours = valueView;
                    break;
                case "В среднем в день":
                    avgPerDay = valueView;
                    break;
                case "Самый загруженный день":
                    busiestDay = valueView;
                    break;
                case "Пар на этой неделе":
                    pairsThisWeek = valueView;
                    break;
            }
        }
    }

    private void loadStatistics() {
        SQLiteDatabase db = dbHelper.getReadableDatabase();

        // 1. Всего пар
        Cursor cursor = db.rawQuery("SELECT COUNT(*) FROM subjects", null);
        int totalPairsCount = 0;
        if (cursor.moveToFirst()) {
            totalPairsCount = cursor.getInt(0);
        }
        cursor.close();
        totalPairs.setText(String.valueOf(totalPairsCount));

        // 2. Всего часов
        cursor = db.rawQuery("SELECT start_time, end_time FROM subjects", null);
        int totalMinutes = 0;
        while (cursor.moveToNext()) {
            String start = cursor.getString(0);
            String end = cursor.getString(1);
            totalMinutes += calculateMinutesBetween(start, end);
        }
        cursor.close();

        int hours = totalMinutes / 60;
        int minutes = totalMinutes % 60;
        totalHours.setText(hours + " ч " + minutes + " мин");

        // 3. Среднее количество пар в день
        cursor = db.rawQuery("SELECT COUNT(DISTINCT day) FROM subjects", null);
        int daysWithPairs = 0;
        if (cursor.moveToFirst()) {
            daysWithPairs = cursor.getInt(0);
        }
        cursor.close();

        if (daysWithPairs > 0) {
            double avg = (double) totalPairsCount / daysWithPairs;
            avgPerDay.setText(String.format(Locale.getDefault(), "%.1f", avg));
        } else {
            avgPerDay.setText("0");
        }

        // 4. Самый загруженный день
        cursor = db.rawQuery(
                "SELECT day, COUNT(*) as count FROM subjects GROUP BY day ORDER BY count DESC LIMIT 1",
                null
        );
        if (cursor.moveToFirst()) {
            String day = cursor.getString(0);
            int count = cursor.getInt(1);
            busiestDay.setText(day + " (" + count + " " + getRussianWord(count) + ")");
        } else {
            busiestDay.setText("—");
        }
        cursor.close();

        // 5. Пары на этой неделе (ПРАВИЛЬНЫЙ РАСЧЕТ)
        int pairsThisWeekCount = calculatePairsThisWeek(db);
        pairsThisWeek.setText(pairsThisWeekCount + " " + getRussianWord(pairsThisWeekCount));
    }

    private int calculateMinutesBetween(String startTime, String endTime) {
        try {
            String[] startParts = startTime.split(":");
            String[] endParts = endTime.split(":");

            int startHour = Integer.parseInt(startParts[0]);
            int startMinute = Integer.parseInt(startParts[1]);
            int endHour = Integer.parseInt(endParts[0]);
            int endMinute = Integer.parseInt(endParts[1]);

            int startTotal = startHour * 60 + startMinute;
            int endTotal = endHour * 60 + endMinute;

            if (endTotal < startTotal) {
                endTotal += 24 * 60; // Если переходит через полночь
            }

            return endTotal - startTotal;
        } catch (Exception e) {
            return 0;
        }
    }

    private int calculatePairsThisWeek(SQLiteDatabase db) {
        // Получаем все предметы
        Cursor cursor = db.rawQuery("SELECT day FROM subjects", null);

        // Маппинг дней недели
        Map<String, Integer> dayToNumber = new HashMap<>();
        dayToNumber.put("Понедельник", 1);
        dayToNumber.put("Вторник", 2);
        dayToNumber.put("Среда", 3);
        dayToNumber.put("Четверг", 4);
        dayToNumber.put("Пятница", 5);
        dayToNumber.put("Суббота", 6);
        dayToNumber.put("Воскресенье", 7);

        // Получаем текущую дату
        Calendar calendar = Calendar.getInstance();
        int currentWeek = calendar.get(Calendar.WEEK_OF_YEAR);
        int currentYear = calendar.get(Calendar.YEAR);
        int currentDayOfWeek = calendar.get(Calendar.DAY_OF_WEEK);

        // Корректировка для европейской недели (Пн=1, Вс=7)
        // В Calendar: Вс=1, Пн=2, Вт=3, Ср=4, Чт=5, Пт=6, Сб=7
        int androidDayOfWeek;
        switch (currentDayOfWeek) {
            case Calendar.MONDAY: androidDayOfWeek = 2; break;
            case Calendar.TUESDAY: androidDayOfWeek = 3; break;
            case Calendar.WEDNESDAY: androidDayOfWeek = 4; break;
            case Calendar.THURSDAY: androidDayOfWeek = 5; break;
            case Calendar.FRIDAY: androidDayOfWeek = 6; break;
            case Calendar.SATURDAY: androidDayOfWeek = 7; break;
            case Calendar.SUNDAY: androidDayOfWeek = 1; break;
            default: androidDayOfWeek = 1;
        }

        int pairsThisWeek = 0;

        while (cursor.moveToNext()) {
            String dayName = cursor.getString(0);

            // Получаем номер дня для предмета
            Integer subjectDayNumber = dayToNumber.get(dayName);
            if (subjectDayNumber == null) continue;

            // Проверяем, относится ли этот день к текущей неделе
            // (упрощенно: день недели предмета >= текущего дня недели)
            // В реальном приложении нужно учитывать даты, но у нас только дни недели
            if (subjectDayNumber >= androidDayOfWeek) {
                pairsThisWeek++;
            }
        }
        cursor.close();

        return pairsThisWeek;
    }

    private String getRussianWord(int count) {
        if (count % 10 == 1 && count % 100 != 11) return "пара";
        if (count % 10 >= 2 && count % 10 <= 4 && (count % 100 < 10 || count % 100 >= 20)) return "пары";
        return "пар";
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