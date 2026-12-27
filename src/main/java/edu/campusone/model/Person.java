package edu.campusone.model;

/**
 * Abstract parent for every person in the university. Student, Teacher and
 * Admin inherit shared identity fields and behaviour from this class.
 */
public abstract class Person {
    private int id;
    private String firstName;
    private String lastName;
    private String email;
    private String phone;

    protected Person() {
    }

    protected Person(int id, String firstName, String lastName, String email, String phone) {
        this.id = id;
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.phone = phone;
    }

    public String getFullName() {
        return ((firstName == null ? "" : firstName) + " " + (lastName == null ? "" : lastName)).trim();
    }

    public String getInitials() {
        String first = firstName == null || firstName.isBlank() ? "" : firstName.substring(0, 1);
        String last = lastName == null || lastName.isBlank() ? "" : lastName.substring(0, 1);
        String initials = (first + last).toUpperCase();
        return initials.isEmpty() ? "?" : initials;
    }

    /** Human-readable role name, overridden by every subclass (polymorphism). */
    public abstract String getRoleTitle();

    /** Unique identifier shown to people, overridden by every subclass. */
    public abstract String getProfileCode();

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }
}
