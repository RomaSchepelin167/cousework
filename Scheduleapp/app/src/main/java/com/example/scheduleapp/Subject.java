package com.example.scheduleapp;

public class Subject {
    private int id;
    private String name, teacher, room, day, startTime, endTime;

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

    public int getId() { return id; }
    public String getName() { return name; }
    public String getTeacher() { return teacher; }
    public String getRoom() { return room; }
    public String getDay() { return day; }
    public String getStartTime() { return startTime; }
    public String getEndTime() { return endTime; }
}