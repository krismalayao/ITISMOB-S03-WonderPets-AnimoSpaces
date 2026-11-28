package com.itismob.s03.wonder.pets.animospaces.model;

import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Locale;

public class ScheduleSlot {
    private String day;
    private String schedule;
    private String courseCode;
    private String section;
    private boolean isAvailable;
    private boolean isSelected;

    public ScheduleSlot(String day, String schedule, String courseCode, String section, boolean isAvailable) {
        this.day = day;
        this.schedule = schedule;
        this.courseCode = courseCode;
        this.section = section;
        this.isAvailable = isAvailable;
        this.isSelected = false;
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

    public void setAvailable(boolean available) {
        isAvailable = available;
    }

    public boolean isSelected() {
        return isSelected;
    }

    public void setSelected(boolean selected) {
        isSelected = selected;
    }

    public String getDateFormatted() {
        if (day == null || day.trim().isEmpty() || day.equalsIgnoreCase("NONE")) {
            return "Oct 15, 2026";
        }
        try {
            Calendar cal = Calendar.getInstance();
            int targetDayOfWeek = -1;
            String d = day.trim().toLowerCase();
            if (d.contains("monday")) targetDayOfWeek = Calendar.MONDAY;
            else if (d.contains("tuesday")) targetDayOfWeek = Calendar.TUESDAY;
            else if (d.contains("wednesday")) targetDayOfWeek = Calendar.WEDNESDAY;
            else if (d.contains("thursday")) targetDayOfWeek = Calendar.THURSDAY;
            else if (d.contains("friday")) targetDayOfWeek = Calendar.FRIDAY;
            else if (d.contains("saturday")) targetDayOfWeek = Calendar.SATURDAY;
            else if (d.contains("sunday")) targetDayOfWeek = Calendar.SUNDAY;

            if (targetDayOfWeek != -1) {
                int currentDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                int daysToAdd = (targetDayOfWeek - currentDayOfWeek + 7) % 7;
                if (daysToAdd == 0) daysToAdd = 7;
                cal.add(Calendar.DAY_OF_YEAR, daysToAdd);
            }
            SimpleDateFormat sdf = new SimpleDateFormat("MMM dd, yyyy", Locale.US);
            return sdf.format(cal.getTime());
        } catch (Exception e) {
            return "Oct 15, 2026";
        }
    }
}
