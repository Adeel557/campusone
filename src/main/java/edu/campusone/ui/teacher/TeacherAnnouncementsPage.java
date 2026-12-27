package edu.campusone.ui.teacher;

import edu.campusone.model.AppSession;
import edu.campusone.model.Role;
import edu.campusone.ui.AnnouncementsFeedPage;
import edu.campusone.ui.MainFrame;

/** Faculty portal: read-only announcements addressed to everyone or to faculty. */
public class TeacherAnnouncementsPage extends AnnouncementsFeedPage {

    public TeacherAnnouncementsPage(AppSession session, MainFrame main) {
        super(Role.TEACHER);
    }
}
