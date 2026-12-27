package edu.campusone.service;

import java.util.List;

/** Standard 4.0 letter-grade scale used by CampusOne. */
public final class StandardGradeScale implements GradeScale {

    public static final StandardGradeScale INSTANCE = new StandardGradeScale();

    private static final List<String> ORDER = List.of("A", "A-", "B+", "B", "B-", "C+", "C", "C-", "D", "F");

    private StandardGradeScale() {
    }

    @Override
    public String gradeFor(double marks) {
        if (marks < 0 || marks > 100) {
            throw new IllegalArgumentException("Marks must be between 0 and 100");
        }
        if (marks >= 90) return "A";
        if (marks >= 85) return "A-";
        if (marks >= 80) return "B+";
        if (marks >= 75) return "B";
        if (marks >= 70) return "B-";
        if (marks >= 65) return "C+";
        if (marks >= 60) return "C";
        if (marks >= 55) return "C-";
        if (marks >= 50) return "D";
        return "F";
    }

    @Override
    public double gradePointFor(String grade) {
        if (grade == null) {
            return 0.0;
        }
        switch (grade.trim().toUpperCase()) {
            case "A":
                return 4.0;
            case "A-":
                return 3.7;
            case "B+":
                return 3.3;
            case "B":
                return 3.0;
            case "B-":
                return 2.7;
            case "C+":
                return 2.3;
            case "C":
                return 2.0;
            case "C-":
                return 1.7;
            case "D":
                return 1.0;
            case "F":
                return 0.0;
            default:
                return 0.0;
        }
    }

    @Override
    public String remarkFor(String grade) {
        if (grade == null) {
            return "";
        }
        switch (grade.trim().toUpperCase()) {
            case "A":
                return "Outstanding";
            case "A-":
                return "Excellent";
            case "B+":
                return "Very Good";
            case "B":
                return "Good";
            case "B-":
                return "Satisfactory";
            case "C+":
                return "Above Average";
            case "C":
                return "Average";
            case "C-":
                return "Below Average";
            case "D":
                return "Marginal Pass";
            case "F":
                return "Fail";
            default:
                return "";
        }
    }

    @Override
    public List<String> gradesInOrder() {
        return ORDER;
    }

    public static boolean isPassing(String grade) {
        return grade != null && !"F".equalsIgnoreCase(grade.trim());
    }
}
