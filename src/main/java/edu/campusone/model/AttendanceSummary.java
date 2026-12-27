package edu.campusone.model;

/** Aggregated attendance for one student in one course. */
public class AttendanceSummary {
    private int courseId;
    private String courseCode;
    private String courseTitle;
    private int creditHours;
    private int totalSessions;
    private int present;
    private int absent;
    private int late;
    private int excused;

    public int getAttendedSessions() {
        return present + late;
    }

    public double getPercentage() {
        return totalSessions == 0 ? 0.0 : (getAttendedSessions() * 100.0) / totalSessions;
    }

    /** GOOD, WARNING, AT_RISK or NO_DATA. */
    public String getStanding() {
        if (totalSessions == 0) {
            return "NO_DATA";
        }
        double pct = getPercentage();
        if (pct >= 85.0) {
            return "GOOD";
        }
        if (pct >= 75.0) {
            return "WARNING";
        }
        return "AT_RISK";
    }

    public String getStandingLabel() {
        switch (getStanding()) {
            case "GOOD":
                return "Good";
            case "WARNING":
                return "Watch";
            case "AT_RISK":
                return "At risk";
            default:
                return "No data";
        }
    }

    public int getCourseId() {
        return courseId;
    }

    public void setCourseId(int courseId) {
        this.courseId = courseId;
    }

    public String getCourseCode() {
        return courseCode;
    }

    public void setCourseCode(String courseCode) {
        this.courseCode = courseCode;
    }

    public String getCourseTitle() {
        return courseTitle;
    }

    public void setCourseTitle(String courseTitle) {
        this.courseTitle = courseTitle;
    }

    public int getCreditHours() {
        return creditHours;
    }

    public void setCreditHours(int creditHours) {
        this.creditHours = creditHours;
    }

    public int getTotalSessions() {
        return totalSessions;
    }

    public void setTotalSessions(int totalSessions) {
        this.totalSessions = totalSessions;
    }

    public int getPresent() {
        return present;
    }

    public void setPresent(int present) {
        this.present = present;
    }

    public int getAbsent() {
        return absent;
    }

    public void setAbsent(int absent) {
        this.absent = absent;
    }

    public int getLate() {
        return late;
    }

    public void setLate(int late) {
        this.late = late;
    }

    public int getExcused() {
        return excused;
    }

    public void setExcused(int excused) {
        this.excused = excused;
    }
}
