package edu.campusone.ui.admin;

import edu.campusone.model.AppSession;
import edu.campusone.model.Fee;
import edu.campusone.service.FeeService;
import edu.campusone.service.ReportService;
import edu.campusone.service.StudentService;
import edu.campusone.ui.MainFrame;
import edu.campusone.ui.Notifications;
import edu.campusone.ui.Refreshable;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.RoundedPanel;
import edu.campusone.ui.components.SimpleTableModel;
import edu.campusone.ui.components.StatCard;
import edu.campusone.ui.dialogs.FeeDialog;
import edu.campusone.ui.dialogs.PaymentDialog;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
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

/** Admin module: fee invoices, collections, overdue tracking and invoice management. */
public class FinancePage extends JPanel implements Refreshable {

    private final FeeService service = new FeeService();
    private final StudentService studentService = new StudentService();
    private final ReportService reportService = new ReportService();

    private final StatCard billedCard = new StatCard("Total billed", "PKR 0", "All invoices",
            FontAwesomeSolid.FILE_INVOICE_DOLLAR, Theme.PRIMARY, Theme.PRIMARY_SOFT);
    private final StatCard collectedCard = new StatCard("Collected", "PKR 0", "Payments received",
            FontAwesomeSolid.CHECK_CIRCLE, Theme.SUCCESS, Theme.SUCCESS_SOFT);
    private final StatCard outstandingCard = new StatCard("Outstanding", "PKR 0", "Still to collect",
            FontAwesomeSolid.HOURGLASS_HALF, Theme.WARNING, Theme.WARNING_SOFT);
    private final StatCard overdueCard = new StatCard("Overdue invoices", "0", "Past due date",
            FontAwesomeSolid.EXCLAMATION_TRIANGLE, Theme.DANGER, Theme.DANGER_SOFT);

    private final SimpleTableModel<Fee> model = new SimpleTableModel<>(List.of(
            new SimpleTableModel.Column<>("Invoice", 205, Fee::getTitle),
            new SimpleTableModel.Column<>("Student", 150, Fee::getStudentName),
            new SimpleTableModel.Column<>("Roll No", 118, Fee::getRollNo),
            new SimpleTableModel.Column<>("Amount", 105, f -> Ui.formatMoney(f.getAmount())),
            new SimpleTableModel.Column<>("Balance", 100, f -> Ui.formatMoney(f.getBalance())),
            new SimpleTableModel.Column<>("Due Date", 100, f -> Ui.formatDate(f.getDueDate())),
            new SimpleTableModel.Column<>("Status", 90, Fee::getStatus)));
    private final JTable table = new JTable(model);
    private final JTextField search = Ui.searchField("Search student, roll no or invoice…");
    private final JComboBox<String> statusFilter = Ui.combo();
    private final JButton newButton = Ui.primaryButton("New invoice", FontAwesomeSolid.PLUS);
    private final JButton payButton = Ui.button("Mark as paid", FontAwesomeSolid.CHECK_CIRCLE, Ui.ButtonKind.SUCCESS);
    private final JButton receiptButton = Ui.softButton("Receipt", FontAwesomeSolid.FILE_CODE);
    private final JButton exportCsvButton = Ui.secondaryButton("Export CSV", FontAwesomeSolid.FILE_CSV);
    private final JButton editButton = Ui.secondaryButton("Edit", FontAwesomeSolid.PEN);
    private final JButton deleteButton = Ui.dangerButton("Delete", FontAwesomeSolid.TRASH_ALT);
    private final JLabel countLabel = Ui.label("0 invoices", 12.5f, Font.BOLD, Theme.TEXT_SECONDARY);
    private List<Fee> currentRows = List.of();

    public FinancePage(AppSession session, MainFrame main) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 14));

        statusFilter.addItem("All statuses");
        statusFilter.addItem("PAID");
        statusFilter.addItem("PENDING");
        statusFilter.addItem("OVERDUE");
        statusFilter.setPreferredSize(new Dimension(135, 38));
        search.setPreferredSize(new Dimension(250, 38));
        Ui.onTextChange(search, this::reload);
        statusFilter.addActionListener(e -> reload());
        newButton.addActionListener(e -> openDialog(null));
        editButton.addActionListener(e -> openDialog(selected()));
        payButton.addActionListener(e -> paySelected());
        receiptButton.addActionListener(e -> exportReceipt());
        exportCsvButton.addActionListener(e -> exportCsv());
        deleteButton.addActionListener(e -> deleteSelected());

        JPanel cards = new JPanel(new GridLayout(1, 4, 14, 0));
        cards.setOpaque(false);
        cards.add(billedCard);
        cards.add(collectedCard);
        cards.add(outstandingCard);
        cards.add(overdueCard);

        RoundedPanel toolbar = new RoundedPanel(new BorderLayout(10, 0), Color.WHITE, 16, Theme.BORDER);
        toolbar.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel filters = Ui.transparentPanel(new BorderLayout(8, 0));
        JPanel combos = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        combos.add(statusFilter);
        filters.add(search, BorderLayout.CENTER);
        filters.add(combos, BorderLayout.EAST);
        JPanel actions = Ui.transparentPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.add(deleteButton);
        actions.add(editButton);
        actions.add(receiptButton);
        actions.add(payButton);
        actions.add(newButton);
        toolbar.add(filters, BorderLayout.CENTER);
        toolbar.add(actions, BorderLayout.EAST);

        JPanel north = Ui.vertical();
        cards.setAlignmentX(LEFT_ALIGNMENT);
        cards.setMaximumSize(new Dimension(Integer.MAX_VALUE, 122));
        cards.setPreferredSize(new Dimension(900, 122));
        toolbar.setAlignmentX(LEFT_ALIGNMENT);
        toolbar.setMaximumSize(new Dimension(Integer.MAX_VALUE, 68));
        north.add(cards);
        north.add(Ui.vgap(14));
        north.add(toolbar);
        add(north, BorderLayout.NORTH);

        Ui.configureTable(table, model);
        table.setAutoCreateRowSorter(true);
        Ui.centerColumns(table, 3, 4, 5);
        Ui.badgeColumn(table, 6);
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
        JPanel footerLeft = Ui.transparentPanel(new FlowLayout(FlowLayout.LEFT, 12, 0));
        footerLeft.add(countLabel);
        exportCsvButton.setFont(Ui.font(Font.BOLD, 12f));
        exportCsvButton.setBorder(new EmptyBorder(5, 10, 5, 10));
        footerLeft.add(exportCsvButton);
        footer.add(footerLeft, BorderLayout.WEST);
        footer.add(Ui.muted("“Mark as paid” records a demo payment for the full outstanding balance"), BorderLayout.EAST);
        card.add(footer, BorderLayout.SOUTH);
        add(card, BorderLayout.CENTER);
        updateActions();
    }

    @Override
    public void refreshData() {
        reload();
    }

    private void reload() {
        FeeService.FeeSummary summary = service.summary();
        billedCard.setValue(Ui.formatMoney(summary.totalBilled()));
        collectedCard.setValue(Ui.formatMoney(summary.totalCollected()));
        outstandingCard.setValue(Ui.formatMoney(summary.totalOutstanding()));
        outstandingCard.setCaption(summary.unpaidCount() + " unpaid invoice" + (summary.unpaidCount() == 1 ? "" : "s"));
        overdueCard.setValue(String.valueOf(summary.overdueCount()));
        overdueCard.setCaption(summary.overdueCount() == 1 ? "needs follow-up" : "need follow-up");

        String status = (String) statusFilter.getSelectedItem();
        if ("All statuses".equals(status)) {
            status = null;
        }
        List<Fee> rows = service.search(search.getText(), status);
        currentRows = rows;
        model.setRows(rows);
        countLabel.setText(rows.size() + (rows.size() == 1 ? " invoice" : " invoices"));
        updateActions();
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
        boolean hasSelection = fee != null;
        editButton.setEnabled(hasSelection);
        deleteButton.setEnabled(hasSelection);
        receiptButton.setEnabled(hasSelection);
        payButton.setEnabled(hasSelection && !fee.isPaid());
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
                    "Receipt saved to:\n\n" + file.getAbsolutePath() + "\n\nOpen it in your browser now?",
                    "Receipt exported");
            if (open && Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(file.toURI());
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Export invoices as CSV");
        chooser.setSelectedFile(new File("CampusOne-Invoices.csv"));
        chooser.setFileFilter(new FileNameExtensionFilter("CSV spreadsheet (*.csv)", "csv"));
        if (chooser.showSaveDialog(this) != JFileChooser.APPROVE_OPTION || chooser.getSelectedFile() == null) {
            return;
        }
        File file = chooser.getSelectedFile();
        if (!file.getName().toLowerCase(Locale.ENGLISH).endsWith(".csv")) {
            file = new File(file.getParentFile(), file.getName() + ".csv");
        }
        try {
            reportService.exportFeesCsv(currentRows, file);
            Notifications.success(this, "Exported " + currentRows.size() + " invoice(s) to:\n" + file.getAbsolutePath());
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void openDialog(Fee fee) {
        try {
            FeeDialog dialog = new FeeDialog(SwingUtilities.getWindowAncestor(this), fee, studentService.findAll());
            if (dialog.showDialog()) {
                Fee saved = dialog.saved();
                reload();
                Notifications.success(this, fee == null
                        ? "Invoice created successfully.\n" + saved.getTitle() + " for " + saved.getStudentName()
                        + " — " + Ui.formatMoney(saved.getAmount()) + "."
                        : "Invoice updated successfully. Current status: "
                        + edu.campusone.ui.components.BadgeRenderer.pretty(saved.getStatus()) + ".");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void paySelected() {
        Fee fee = selected();
        if (fee == null || fee.isPaid()) {
            return;
        }
        try {
            PaymentDialog dialog = new PaymentDialog(SwingUtilities.getWindowAncestor(this), fee);
            if (dialog.showDialog()) {
                Fee paid = dialog.paidFee();
                reload();
                Notifications.success(this, "Payment recorded successfully.\n"
                        + Ui.formatMoney(paid.getAmount()) + " received from " + paid.getStudentName()
                        + " (" + paid.getRollNo() + ") via " + paid.getPaymentMethod() + ".");
            }
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }

    private void deleteSelected() {
        Fee fee = selected();
        if (fee == null) {
            return;
        }
        boolean confirmed = Notifications.confirm(this,
                "Delete the invoice “" + fee.getTitle() + "” for " + fee.getStudentName() + "?\n\n"
                        + (fee.isPaid() ? "This invoice is already PAID. " : "") + "This action cannot be undone.",
                "Delete invoice");
        if (!confirmed) {
            return;
        }
        try {
            if (service.delete(fee.getId())) {
                Notifications.success(this, "Invoice deleted successfully.");
            } else {
                Notifications.error(this, "The invoice no longer exists in the database.");
            }
            reload();
        } catch (Exception ex) {
            Notifications.error(this, ex);
        }
    }
}
