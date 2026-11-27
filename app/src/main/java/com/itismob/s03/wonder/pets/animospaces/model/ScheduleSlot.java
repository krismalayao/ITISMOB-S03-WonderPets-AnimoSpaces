package com.itismob.s03.wonder.pets.animospaces.model;

public class ScheduleSlot {
    private String day;
    private String schedule;
    private String courseCode;
    private String section;
    private boolean isAvailable;

    public ScheduleSlot(String day, String schedule, String courseCode, String section, boolean isAvailable) {
        this.day = day;
        this.schedule = schedule;
        this.courseCode = courseCode;
        this.section = section;
        this.isAvailable = isAvailable;
    }

    public String getDay() {
        return day;
    }

    public String getSchedule() {
        return schedule;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public String getSection() {
        return section;
    }

    public boolean isAvailable() {
        return isAvailable;
    }
}
