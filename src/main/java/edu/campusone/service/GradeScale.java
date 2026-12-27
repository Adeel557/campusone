package edu.campusone.service;

import java.util.List;

/**
 * Abstraction for converting numeric marks to letter grades and grade points.
 * A different grading policy can be plugged in without touching the UI.
 */
public interface GradeScale {

    String gradeFor(double marks);

    double gradePointFor(String grade);

    String remarkFor(String grade);

    List<String> gradesInOrder();
}
