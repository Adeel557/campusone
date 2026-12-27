package edu.campusone.model;

/** The signed-in user together with their role-specific profile. */
public class AppSession {
    private final User user;
    private final Student student;
    private final Teacher teacher;
    private final Admin admin;

    private AppSession(User user, Student student, Teacher teacher, Admin admin) {
        this.user = user;
        this.student = student;
        this.teacher = teacher;
        this.admin = admin;
    }

    public static AppSession forAdmin(User user) {
        return new AppSession(user, null, null, new Admin(user.getId(), user.getFullName(), user.getEmail()));
    }

    public static AppSession forStudent(User user, Student student) {
        return new AppSession(user, student, null, null);
    }

    public static AppSession forTeacher(User user, Teacher teacher) {
        return new AppSession(user, null, teacher, null);
    }

    public User getUser() {
        return user;
    }

    public Role getRole() {
        return user.getRole();
    }

    public int getUserId() {
        return user.getId();
    }

    public String getEmail() {
        return user.getEmail();
    }

    public String getDisplayName() {
        if (student != null) {
            return student.getFullName();
        }
        if (teacher != null) {
            return teacher.getFullName();
        }
        return user.getFullName();
    }

    public String getInitials() {
        if (student != null) {
            return student.getInitials();
        }
        if (teacher != null) {
            return teacher.getInitials();
        }
        if (admin != null) {
            return admin.getInitials();
        }
        return "?";
    }

    public Student getStudent() {
        return student;
    }

    public Teacher getTeacher() {
        return teacher;
    }

    public Admin getAdmin() {
        return admin;
    }

    /** Polymorphic view of the signed-in profile (Student, Teacher or Admin). */
    public Person getPerson() {
        if (student != null) {
            return student;
        }
        if (teacher != null) {
            return teacher;
        }
        return admin;
    }
}
