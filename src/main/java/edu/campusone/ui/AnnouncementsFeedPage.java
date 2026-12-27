package edu.campusone.ui;

import edu.campusone.model.Announcement;
import edu.campusone.model.Role;
import edu.campusone.service.AnnouncementService;
import edu.campusone.ui.components.AnnouncementFeed;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Read-only announcement feed shared by the faculty and student portals.
 * Only notices addressed to "Everyone" or to the signed-in role are shown.
 */
public class AnnouncementsFeedPage extends JPanel implements Refreshable {

    private final AnnouncementService service = new AnnouncementService();
    private final Role role;
    private final JTextField search = Ui.searchField("Search announcements…");
    private final JLabel countLabel = Ui.label("", 12.5f, java.awt.Font.BOLD, Theme.TEXT_SECONDARY);
    private final AnnouncementFeed feed = new AnnouncementFeed();
    private List<Announcement> loaded = List.of();

    public AnnouncementsFeedPage(Role role) {
        this.role = role;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        search.setPreferredSize(new Dimension(300, 38));
        Ui.onTextChange(search, this::applyFilter);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel left = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        left.add(search);
        toolbar.add(left, BorderLayout.CENTER);
        toolbar.add(countLabel, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        JScrollPane scroll = Ui.pageScroll(feed);
        add(scroll, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        try {
            loaded = service.findForRole(role);
        } catch (Exception ex) {
            loaded = List.of();
            Notifications.error(this, ex);
        }
        applyFilter();
    }

    private void applyFilter() {
        String keyword = search.getText() == null ? "" : search.getText().trim().toLowerCase(Locale.ENGLISH);
        List<Announcement> visible = new ArrayList<>();
        for (Announcement a : loaded) {
            if (keyword.isEmpty()
                    || (a.getTitle() != null && a.getTitle().toLowerCase(Locale.ENGLISH).contains(keyword))
                    || (a.getBody() != null && a.getBody().toLowerCase(Locale.ENGLISH).contains(keyword))) {
                visible.add(a);
            }
        }
        countLabel.setText(visible.size() + (visible.size() == 1 ? " announcement" : " announcements"));
        feed.setAnnouncements(visible, 820);
    }
}
