package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.Role;
import edu.campusone.ui.AnnouncementsFeedPage;
import edu.campusone.ui.MainFrame;

/** Student portal: read-only announcements addressed to everyone or to students. */
public class StudentAnnouncementsPage extends AnnouncementsFeedPage {

    public StudentAnnouncementsPage(AppSession session, MainFrame main) {
        super(Role.STUDENT);
    }
}
