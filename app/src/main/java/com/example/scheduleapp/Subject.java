package com.example.scheduleapp;

public class Subject {
    private int id;
    private String name, teacher, room, day, startTime, endTime, startDate, endDate;
    private int color = -1;
    private boolean isActive = true;

    public Subject(int id, String name, String teacher, String room,
                   String day, String startTime, String endTime) {
        this.id = id;
        this.name = name;
        this.teacher = teacher;
        this.room = room;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Subject(int id, String name, String teacher, String room,
                   String day, String startTime, String endTime, int color,
                   String startDate, String endDate, boolean isActive) {
        this.id = id;
        this.name = name;
        this.teacher = teacher;
        this.room = room;
        this.day = day;
        this.startTime = startTime;
        this.endTime = endTime;
        this.color = color;
        this.startDate = startDate;
        this.endDate = endDate;
        this.isActive = isActive;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getTeacher() { return teacher; }
    public String getRoom() { return room; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
    public int getColor() { return color; }
    public String getStartDate() { return startDate; }
    public String getEndDate() { return endDate; }
    public boolean isActive() { return isActive; }

    public void setColor(int color) { this.color = color; }
    public void setStartDate(String startDate) { this.startDate = startDate; }
    public void setEndDate(String endDate) { this.endDate = endDate; }
    public void setActive(boolean active) { isActive = active; }
}