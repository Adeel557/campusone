package edu.campusone.ui.admin;

import edu.campusone.model.Announcement;
import edu.campusone.model.AppSession;
import edu.campusone.service.AnnouncementService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.Option;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.dialogs.AnnouncementDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/** Admin module: publish, pin, edit and remove announcements. */
public class AdminAnnouncementsPage extends JPanel implements Refreshable {

    private final AppSession session;
    private final AnnouncementService service = new AnnouncementService();

    private final SimpleTableModel<Announcement> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Title", 290, Announcement::getTitle),
            new SimpleTableModel.Column<>("Audience", 95, Announcement::getAudience),
            new SimpleTableModel.Column<>("Priority", 95, Announcement::getPriority),
            new SimpleTableModel.Column<>("Pinned", 75, a -> a.isPinned() ? "PINNED" : "—"),
            new SimpleTableModel.Column<>("Posted By", 160, a -> a.getPostedByName() == null ? "CampusOne Administration" : a.getPostedByName()),
            new SimpleTableModel.Column<>("Published", 140, a -> Ui.relativeTime(a.getCreatedAt()))));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search notices…");
    private final JComboBox<Option<String>> audienceFilter = Ui.combo();
    private final JComboBox<String> priorityFilter = Ui.combo();
    private final JButton newButton = Ui.primaryButton("New announcement", FontAwesomeSolid.PLUS);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton pinButton = Ui.softButton("Pin to top", FontAwesomeSolid.THUMBTACK);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JLabel countLabel = Ui.label("0 announcements", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);

    public AdminAnnouncementsPage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        audienceFilter.addItem(Option.of(null, "All audiences"));
        audienceFilter.addItem(Option.of("ALL", "Everyone"));
        audienceFilter.addItem(Option.of("STUDENTS", "Students"));
        audienceFilter.addItem(Option.of("TEACHERS", "Faculty"));
        audienceFilter.addItem(Option.of("ADMINS", "Administrators"));
        audienceFilter.setPreferredSize(new Dimension(138, 38));
        priorityFilter.addItem("All priorities");
        priorityFilter.addItem("NORMAL");
        priorityFilter.addItem("IMPORTANT");
        priorityFilter.addItem("URGENT");
        priorityFilter.setPreferredSize(new Dimension(132, 38));
        search.setPreferredSize(new Dimension(165, 38));

        Ui.onTextChange(search, this::reload);
        audienceFilter.addActionListener(e -> reload());
        priorityFilter.addActionListener(e -> reload());
        newButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        deleteButton.addActionListener(e -> deleteSelected());
        pinButton.addActionListener(e -> togglePin());

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        JPanel combos = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        combos.add(audienceFilter);
        combos.add(priorityFilter);
        filters.add(search, BorderLayout.CENTER);
        filters.add(combos, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(deleteButton);
        actions.add(pinButton);
        actions.add(editButton);
        actions.add(newButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);
        add(toolbar, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.badgeColumn(table, 1, 2, 3);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && selected() != null) {
                    openDialog(selected());
                }
            }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        card.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(Ui.muted("Pinned announcements always appear first in every portal"), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        reload();
    }

    private void reload() {
        String keyword = search.getText();
        String priority = (String) priorityFilter.getSelectedItem();
        if ("All priorities".equals(priority)) {
            priority = null;
        }
        String audience = null;
        if (audienceFilter.getSelectedItem() instanceof Option<?> option) {
            audience = (String) option.getValue();
        }
        List<Announcement> rows = service.search(keyword, priority, audience);
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " announcement" : " announcements"));
        updateActions();
    }

    private Announcement selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < model.getRowCount() ? model.getRowAt(modelRow) : null;
    }

    private void updateActions() {
        Announcement a = selected();
        boolean hasSelection = a != null;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
        pinButton.setEnabled(hasSelection);
        pinButton.setText(a != null && a.isPinned() ? "Unpin" : "Pin to top");
    }

    private void openDialog(Announcement announcement) {
        try {
            AnnouncementDialog dialog = new AnnouncementDialog(SwingUtilities.getWindowAncestor(this), announcement,
                    session.getUserId());
            if (dialog.showDialog()) {
                reload();
                Notifications.success(this, announcement == null
                        ? "Announcement published successfully and is now visible to its audience."
                        : "Announcement updated successfully.");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void togglePin() {
        Announcement a = selected();
        if (a == null) {
            return;
        }
        try {
            boolean pin = !a.isPinned();
            service.setPinned(a.getId(), pin);
            reload();
            Notifications.success(this, pin ? "Announcement pinned to the top of the feed."
                    : "Announcement unpinned.");
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void deleteSelected() {
        Announcement a = selected();
        if (a == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Delete the announcement “" + a.getTitle() + "”?\n\nIt will immediately disappear from every portal. "
                        + "This action cannot be undone.",
                "Delete announcement");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(a.getId())) {
                Notifications.success(this, "Announcement deleted successfully.");
            } else {
                Notifications.error(this, "The announcement no longer exists.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
