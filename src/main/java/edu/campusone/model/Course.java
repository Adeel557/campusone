package edu.campusone.model;

import java.time.LocalTime;

/** Course catalogue record including its assigned faculty and schedule slot. */
public class Course {
    private int id;
    private String code;
    private String title;
    private String description;
    private Integer departmentId;
    private String departmentName;
    private String departmentCode;
    private int creditHours;
    private int capacity;
    private Integer teacherId;
    private String teacherName;
    private String scheduleDay;
    private LocalTime startTime;
    private LocalTime endTime;
    private String room;
    private String status;
    private int enrolledCount;

    public String getScheduleLabel() {
        if (scheduleDay == null || startTime == null || endTime == null) {
            return "Schedule not set";
        }
        return scheduleDay + "  ·  " + formatTime(startTime) + " – " + formatTime(endTime);
    }

    public String getScheduleShort() {
        if (scheduleDay == null || startTime == null || endTime == null) {
            return "TBA";
        }
        String day = scheduleDay.length() > 3 ? scheduleDay.substring(0, 3) : scheduleDay;
        return day + " " + formatTime(startTime);
    }

    public static String formatTime(LocalTime time) {
        if (time == null) {
            return "";
        }
        int hour = time.getHour();
        int minute = time.getMinute();
        String suffix = hour >= 12 ? "PM" : "AM";
        int displayHour = hour % 12;
        if (displayHour == 0) {
            displayHour = 12;
        }
        return String.format("%d:%02d %s", displayHour, minute, suffix);
    }

    public String getAssignedTeacher() {
        return teacherName == null || teacherName.isBlank() ? "Unassigned" : teacherName;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        this.departmentName = departmentName;
    }

    public String getDepartmentCode() {
        return departmentCode;
    }

    public void setDepartmentCode(String departmentCode) {
        this.departmentCode = departmentCode;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public void setCreditHours(int creditHours) {
        this.creditHours = creditHours;
    }

    public int getCapacity() {
        return capacity;
    }

    public void setCapacity(int capacity) {
        this.capacity = capacity;
    }

    public Integer getTeacherId() {
        return teacherId;
    }

    public void setTeacherId(Integer teacherId) {
        this.teacherId = teacherId;
    }

    public String getTeacherName() {
        return teacherName;
    }

    public void setTeacherName(String teacherName) {
        this.teacherName = teacherName;
    }

    public String getScheduleDay() {
        return scheduleDay;
    }

    public void setScheduleDay(String scheduleDay) {
        this.scheduleDay = scheduleDay;
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalTime startTime) {
        this.startTime = startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalTime endTime) {
        this.endTime = endTime;
    }

    public String getRoom() {
        return room;
    }

    public void setRoom(String room) {
        this.room = room;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public int getEnrolledCount() {
        return enrolledCount;
    }

    public void setEnrolledCount(int enrolledCount) {
        this.enrolledCount = enrolledCount;
    }
}
