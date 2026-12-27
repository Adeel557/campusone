package edu.campusone.ui.dialogs;

import edu.campusone.exception.AppException;
import edu.campusone.model.Announcement;
import edu.campusone.service.AnnouncementService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import java.awt.Dimension;
import java.awt.Window;
import java.util.List;

/** Add / edit form for an announcement. */
public class AnnouncementDialog extends FormDialog {

    private final AnnouncementService service = new AnnouncementService();
    private final Announcement original;
    private final int postedBy;
    private Announcement saved;

    private final JTextField title = Ui.field("e.g. Midterm examination schedule");
    private final JComboBox<Option<String>> audience = Ui.combo();
    private final JComboBox<String> priority = Ui.combo();
    private final JCheckBox pinned = new JCheckBox("Pin this announcement to the top of every feed");
    private final JTextArea body = Ui.textArea(8, "Write the full announcement message…");

    public AnnouncementDialog(Window owner, Announcement announcement, int postedBy) {
        super(owner, announcement == null ? "New announcement" : "Edit announcement",
                announcement == null ? "Share news with everyone or target a specific audience. Pinned notices always appear first."
                        : "Update the notice text, audience or priority.",
                FontAwesomeSolid.BULLHORN, Theme.PURPLE, Theme.PURPLE_SOFT, 640, announcement == null ? "Publish announcement" : "Save changes");
        this.original = announcement;
        this.postedBy = postedBy;

        audience.addItem(Option.of("ALL", "Everyone — students, faculty and staff"));
        audience.addItem(Option.of("STUDENTS", "Students only"));
        audience.addItem(Option.of("TEACHERS", "Faculty only"));
        audience.addItem(Option.of("ADMINS", "Administrators only"));
        for (String value : new String[]{"NORMAL", "IMPORTANT", "URGENT"}) {
            priority.addItem(value);
        }
        pinned.setOpaque(false);
        pinned.setFont(Ui.font(java.awt.Font.PLAIN, 13.5f));
        pinned.setForeground(Theme.TEXT);
        pinned.setFocusPainted(false);

        addField("Title", title, 0, 0, 2);
        addField("Audience", audience, 0, 1);
        addField("Priority", priority, 1, 1);
        javax.swing.JScrollPane bodyScroll = Ui.textAreaScroll(body);
        bodyScroll.setPreferredSize(new Dimension(580, 125));
        addField("Message", bodyScroll, 0, 2, 2);
        pinned.setAlignmentX(LEFT_ALIGNMENT);
        addWideComponent(pinned, 3);
        addWideComponent(note("Audience <b>Everyone</b> is visible in all portals. Targeted notices only appear in the "
                + "chosen portal and can always be managed by administrators."), 4);

        if (announcement == null) {
            audience.setSelectedIndex(0);
            priority.setSelectedItem("NORMAL");
        } else {
            title.setText(announcement.getTitle());
            selectOption(audience, announcement.getAudience());
            priority.setSelectedItem(announcement.getPriority());
            pinned.setSelected(announcement.isPinned());
            body.setText(announcement.getBody());
            body.setCaretPosition(0);
        }
    }

    public Announcement saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Announcement a = original == null ? new Announcement() : original;
        a.setTitle(text(title));
        a.setAudience(selectedValue(audience));
        a.setPriority((String) priority.getSelectedItem());
        a.setBody(body.getText());
        a.setPinned(pinned.isSelected());
        if (original == null) {
            a.setPostedBy(postedBy);
        }
        if (a.getBody() == null || a.getBody().trim().length() < 10) {
            throw new AppException("Announcement message must be at least 10 characters long.");
        }
        saved = service.save(a);
        return true;
    }
}
