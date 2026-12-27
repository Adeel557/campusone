package edu.campusone.model;

/** The three portals supported by CampusOne. */
public enum Role {
    ADMIN("Administrator", "ADMINS"),
    TEACHER("Faculty", "TEACHERS"),
    STUDENT("Student", "STUDENTS");

    private final String label;
    private final String audience;

    Role(String label, String audience) {
        this.label = label;
        this.audience = audience;
    }

    public String getLabel() {
        return label;
    }

    /** The announcements audience value that belongs to this role. */
    public String getAudience() {
        return audience;
    }
}
