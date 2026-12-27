package edu.campusone.model;

/** Administrator profile built from an authenticated admin user. */
public class Admin extends Person {

    public Admin(int id, String fullName, String email) {
        super(id, firstNameOf(fullName), lastNameOf(fullName), email, null);
    }

    private static String firstNameOf(String fullName) {
        String name = fullName == null ? "" : fullName.trim();
        int split = name.indexOf(' ');
        return split > 0 ? name.substring(0, split) : name;
    }

    private static String lastNameOf(String fullName) {
        String name = fullName == null ? "" : fullName.trim();
        int split = name.indexOf(' ');
        return split > 0 ? name.substring(split + 1) : "";
    }

    @Override
    public String getRoleTitle() {
        return "Administrator";
    }

    @Override
    public String getProfileCode() {
        return "ADMIN-" + getId();
    }
}
