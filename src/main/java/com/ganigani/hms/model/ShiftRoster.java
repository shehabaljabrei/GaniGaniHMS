package com.ganigani.hms.model;

import java.time.*;
import com.ganigani.hms.util.Validation;

public class ShiftRoster {
    private String doctorId;
    private DayOfWeek dayOfWeek;
    private LocalTime startTime;
    private LocalTime endTime;

    public ShiftRoster(String doctor, DayOfWeek day, LocalTime start, LocalTime end) {
        doctorId = Validation.field(doctor, "Doctor");
        if (day == null || start == null || end == null) {
            throw new IllegalArgumentException("Choose a day, start time and end time.");
        }
        dayOfWeek = day;
        startTime = start;
        endTime = end;
        if (!end.isAfter(start)) {
            throw new IllegalArgumentException("End time must be after start time; split overnight shifts across days.");
        }
    }

    public String getDoctorId() {
        return doctorId;
    }

    public DayOfWeek getDayOfWeek() {
        return dayOfWeek;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public boolean overlaps(ShiftRoster other) {
        return doctorId.equals(other.doctorId)
                && dayOfWeek == other.dayOfWeek
                && startTime.isBefore(other.endTime)
                && other.startTime.isBefore(endTime);
    }

    public String toLine() {
        return doctorId + "|" + dayOfWeek + "|" + startTime + "|" + endTime;
    }

    public static ShiftRoster from(String[] row) {
        return new ShiftRoster(row[0], DayOfWeek.valueOf(row[1]), LocalTime.parse(row[2]), LocalTime.parse(row[3]));
    }
}
