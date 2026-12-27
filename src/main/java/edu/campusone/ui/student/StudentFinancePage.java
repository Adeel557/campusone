package edu.campusone.ui.student;

import edu.campusone.model.AppSession;
import edu.campusone.model.Fee;
import edu.campusone.model.Student;
import edu.campusone.service.FeeService;
import edu.campusone.service.ReportService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.BadgeRenderer;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.components.StatCard;
import edu.campusone.ui.dialogs.PaymentDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Desktop;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.Locale;

/** Student module: invoices, outstanding balance and simulated online payment. */
public class StudentFinancePage extends JPanel implements Refreshable {

    private final AppSession session;
    private final FeeService service = new FeeService();
    private final ReportService reportService = new ReportService();

    private final StatCard billedCard = new StatCard("Total billed", "PKR 0", "All invoices raised",
            FontAwesomeSolid.FILE_INVOICE_DOLLAR, Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard paidCard = new StatCard("Paid", "PKR 0", "Payments received",
            FontAwesomeSolid.CHECK_CIRCLE, Theme.SUCCESS, Theme.SUCCESS_SOFT);
    private final StatCard balanceCard = new StatCard("Outstanding balance", "PKR 0", "Still payable",
            FontAwesomeSolid.HOURGLASS_HALF, Theme.WARNING, Theme.WARNING_SOFT);
    private final StatCard overdueCard = new StatCard("Overdue invoices", "0", "Past due date",
            FontAwesomeSolid.EXCLAMATION_TRIANGLE, Theme.DANGER, Theme.DANGER_SOFT);

    private final SimpleTableModel<Fee> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Invoice", 230, Fee::getTitle),
            new SimpleTableModel.Column<>("Amount", 105, f -> Ui.formatMoney(f.getAmount())),
            new SimpleTableModel.Column<>("Paid", 100, f -> Ui.formatMoney(f.getPaidAmount())),
            new SimpleTableModel.Column<>("Balance", 100, f -> Ui.formatMoney(f.getBalance())),
            new SimpleTableModel.Column<>("Due Date", 105, f -> Ui.formatDate(f.getDueDate())),
            new SimpleTableModel.Column<>("Status", 95, Fee::getStatus),
            new SimpleTableModel.Column<>("Payment Method", 150, f -> f.getPaymentMethod() == null ? "—" : f.getPaymentMethod())));
    private final JTable table = new JTable(model);
    private final JButton payButton = Ui.button("Pay now", FontAwesomeSolid.CREDIT_CARD, Ui.ButtonKind.PRIMARY);
    private final JButton receiptButton = Ui.softButton("Receipt (HTML)", FontAwesomeSolid.FILE_CODE);
    private final JLabel countLabel = Ui.label("0 invoices", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private final JLabel hintLabel = Ui.muted("Select an invoice to pay online or export a printable receipt");

    public StudentFinancePage(AppSession session, MainFrame main) {
        this.session = session;
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(billedCard);
        cards.add(paidCard);
        cards.add(balanceCard);
        cards.add(overdueCard);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(12, 16, 12, 16));
        JPanel note = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 9, 0));
        JLabel shield = new JLabel(Ui.icon(FontAwesomeSolid.SHIELD_ALT, 14, Theme.SUCCESS));
        note.add(shield);
        note.add(Ui.label("Demo payments only — no real money is transferred. Paying an invoice marks it as PAID instantly.",
                12.5f, Font.PLAIN, Theme.TEXT_SECONDARY));
        toolbar.add(note, BorderLayout.CENTER);
        payButton.addActionListener(e -> paySelected());
        receiptButton.addActionListener(e -> exportReceipt());

        JPanel north = Ui.vertical();
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setPreferredSize(new Dimension(800, 122));
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 58));
        north.add(cards);
        north.add(Ui.vgap(14));
        north.add(toolbar);
        add(north, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 1, 2, 3, 4);
        Ui.badgeColumn(table, 5);
        table.getSelectionModel().addListSelectionListener(e -> updateActions());
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) {
                    paySelected();
                }
            }
        });

        RoundedPanel card = new RoundedPanel(new BorderLayout(), Color.WHITE, 16, Theme.BORDER);
        card.setBorder(new EmptyBorder(6, 6, 8, 6));
        JPanel footer = Ui.transparentPanel(new BorderLayout());
        footer.setBorder(new EmptyBorder(8, 10, 2, 10));
        footer.add(countLabel, BorderLayout.WEST);
        footer.add(hintLabel, BorderLayout.EAST);
        JPanel tableArea = new JPanel(new BorderLayout());
        tableArea.setOpaque(false);
        tableArea.add(Ui.tableScroll(table), BorderLayout.CENTER);
        JPanel actionRow = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 6));
        actionRow.setBorder(new EmptyBorder(0, 4, 2, 4));
        actionRow.add(receiptButton);
        actionRow.add(payButton);
        tableArea.add(actionRow, BorderLayout.SOUTH);
        card.add(tableArea, BorderLayout.CENTER);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
    }

    @Override
    public void refreshData() {
        Student student = session.getStudent();
        if (student == null) {
            return;
        }
        try {
            service.refreshOverdue();
            FeeService.FeeSummary summary = service.summaryForStudent(student.getId());
            billedCard.setValue(Ui.formatMoney(summary.totalBilled()));
            paidCard.setValue(Ui.formatMoney(summary.totalCollected()));
            balanceCard.setValue(Ui.formatMoney(summary.totalOutstanding()));
            balanceCard.setCaption(summary.unpaidCount() + " unpaid invoice" + (summary.unpaidCount() == 1 ? "" : "s"));
            overdueCard.setValue(String.valueOf(summary.overdueCount()));
            overdueCard.setCaption("Action required");

            List<Fee> rows = service.findByStudent(student.getId());
            model.setRows(rows);
            countLabel.setText(rows.size() + (rows.size() == 1 ? " invoice" : " invoices"));
            updateActions();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private Fee selected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return null;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        return modelRow >= 0 && modelRow < model.getRowCount() ? model.getRowAt(modelRow) : null;
    }

    private void updateActions() {
        Fee fee = selected();
        payButton.setEnabled(fee != null && !fee.isPaid());
        receiptButton.setEnabled(fee != null);
    }

    private void exportReceipt() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(fee.isPaid() ? "Save payment receipt" : "Save invoice");
        chooser.setSelectedFile(new File("CampusOne-Receipt-" + fee.getId() + ".html"));
        chooser.setFileFilter(new FileNameExtensionFilter("HTML document (*.html)", "html"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ENGLISH).endsWith(".html")) {
            file = new File(file.getParentFile(), file.getName() + ".html");
        }
        try {
            reportService.exportFeeReceiptHtml(fee, file);
            boolean open = Notifications.confirm(this,
                    (fee.isPaid() ? "Payment receipt" : "Fee invoice") + " saved to:\n\n" + file.getAbsolutePath()
                            + "\n\nOpen it in your browser to preview, print or save as PDF?",
                    "Receipt exported");
            if (open && Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(file.toURI());
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void paySelected() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        if (fee.isPaid()) {
            Notifications.info(this, "This invoice is already fully paid.\n" + fee.getTitle() + " — "
                    + Ui.formatMoney(fee.getAmount()) + " received"
                    + (fee.getPaidAt() == null ? "." : " on " + Ui.formatDateTime(fee.getPaidAt()) + "."));
            return;
        }
        try {
            PaymentDialog dialog = new PaymentDialog(SwingUtilities.getWindowAncestor(this), fee);
            if (dialog.showDialog()) {
                Fee paid = dialog.paidFee();
                refreshData();
                Notifications.success(this, "Payment successful!\n\n"
                        + paid.getTitle() + "\nAmount paid: " + Ui.formatMoney(paid.getAmount())
                        + "\nMethod: " + paid.getPaymentMethod()
                        + (paid.getPaidAt() == null ? "" : "\nDate: " + Ui.formatDateTime(paid.getPaidAt()))
                        + "\nInvoice status: " + BadgeRenderer.pretty(paid.getStatus()));
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
