package com.example.scheduleapp;

public class Template {
    private int id;
    private String name;
    private String teacher;
    private String room;
    private int color;
    private int useCount;

    public Template(int id, String name, String teacher, String room, int color, int useCount) {
        this.id = id;
        this.name = name;
        this.teacher = teacher;
        this.room = room;
        this.color = color;
        this.useCount = useCount;
    }

    public int getId() { return id; }
    public String getName() { return name; }
    public String getTeacher() { return teacher; }
    public String getRoom() { return room; }
    public int getColor() { return color; }
    public int getUseCount() { return useCount; }

    public void setUseCount(int useCount) { this.useCount = useCount; }
}