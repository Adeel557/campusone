package edu.campusone.ui;

/** Implemented by every screen that reloads its data from PostgreSQL on show. */
public interface Refreshable {

    void refreshData();
}
