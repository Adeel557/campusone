package edu.campusone.ui.components;

import edu.campusone.model.Announcement;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.util.List;

/** Read-only, card-based announcement feed used by the faculty and student portals. */
public class AnnouncementFeed extends JPanel {

    public AnnouncementFeed() {
        setOpaque(false);
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setAlignmentX(Component.LEFT_ALIGNMENT);
    }

    public void setAnnouncements(List<Announcement> announcements, int textWidth) {
        removeAll();
        if (announcements == null || announcements.isEmpty()) {
            RoundedPanel empty = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
            empty.setBorder(new EmptyBorder(40, 24, 40, 24));
            JLabel label = Ui.label("No announcements to show right now.", 14f, Font.PLAIN, Theme.MUTED);
            label.setHorizontalAlignment(JLabel.CENTER);
            empty.add(label, BorderLayout.CENTER);
            empty.setAlignmentX(Component.LEFT_ALIGNMENT);
            empty.setMaximumSize(new Dimension(Integer.MAX_VALUE, 120));
            add(empty);
            revalidate();
            repaint();
            return;
        }
        for (Announcement a : announcements) {
            add(card(a, textWidth));
            add(Box.createVerticalStrut(12));
        }
        add(Box.createVerticalGlue());
        revalidate();
        repaint();
    }

    private static AnnouncementCard card(Announcement a, int textWidth) {
        AnnouncementCard card = new AnnouncementCard(a, Math.max(360, textWidth));
        // Let BoxLayout stretch the card to the full feed width, but keep its computed height.
        card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
        return card;
    }

    /** Painted white card. Extends JPanel so BoxLayout can stretch it to the feed width. */
    private static final class AnnouncementCard extends RoundedPanel {
        AnnouncementCard(Announcement a, int textWidth) {
            super(new BorderLayout(0, 10), Color.WHITE, 16, Theme.BORDER);
            setBorder(new EmptyBorder(18, 20, 16, 20));
            setAlignmentX(Component.LEFT_ALIGNMENT);

            JPanel head = Ui.transparentPanel(new BorderLayout(12, 0));
            JPanel titleRow = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            if (a.isPinned()) {
                titleRow.add(new JLabel(Ui.icon(FontAwesomeSolid.THUMBTACK, 13, Theme.WARNING)));
            }
            JLabel title = Ui.label(a.getTitle(), 16.5f, Font.BOLD, Theme.TEXT);
            titleRow.add(title);
            head.add(titleRow, BorderLayout.CENTER);

            JPanel pills = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 6, 0));
            if (!"NORMAL".equals(a.getPriority())) {
                pills.add(Ui.pill(BadgeRenderer.pretty(a.getPriority()), BadgeRenderer.toneFor(a.getPriority())));
            }
            pills.add(Ui.pill(a.getAudienceLabel(), BadgeRenderer.toneFor(a.getAudience())));
            head.add(pills, BorderLayout.EAST);
            add(head, BorderLayout.NORTH);

            JTextArea body = Ui.wrapText(a.getBody() == null ? "" : a.getBody().replace("\r\n", "\n"),
                    textWidth, 13.8f, Font.PLAIN, Theme.TEXT_SECONDARY);
            add(body, BorderLayout.CENTER);

            JPanel meta = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 7, 0));
            JLabel clock = new JLabel(Ui.icon(FontAwesomeSolid.CLOCK, 12, Theme.FAINT));
            clock.setIconTextGap(6);
            meta.add(clock);
            meta.add(Ui.label("Posted by " + (a.getPostedByName() == null ? "CampusOne Administration" : a.getPostedByName())
                    + "  ·  " + Ui.relativeTime(a.getCreatedAt()), 12f, Font.PLAIN, Theme.MUTED));
            add(meta, BorderLayout.SOUTH);
        }
    }
}
