package edu.campusone.ui.dialogs;

import edu.campusone.exception.AppException;
import edu.campusone.model.Fee;
import edu.campusone.service.FeeService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.RoundedPanel;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Window;

/**
 * Simulated payment dialog. No real gateway is contacted: the selected method
 * and a timestamp are stored so the invoice becomes PAID and a receipt summary
 * can be shown to the student.
 */
public class PaymentDialog extends FormDialog {

    private final FeeService service = new FeeService();
    private final Fee fee;
    private final JComboBox<String> method = Ui.combo();
    private Fee paid;

    public PaymentDialog(Window owner, Fee fee) {
        super(owner, "Pay invoice",
                "Complete a demo payment for the full outstanding balance. No real money is transferred.",
                FontAwesomeSolid.CREDIT_CARD, Theme.SUCCESS, Theme.SUCCESS_SOFT, 560, "Pay " + Ui.formatMoney(fee.getBalance()));
        this.fee = fee;

        method.addItem("Debit Card");
        method.addItem("Credit Card");
        method.addItem("Bank Transfer");
        method.addItem("Mobile Wallet");
        method.addItem("Cash at Finance Counter");

        JPanel summary = new RoundedPanel(new BorderLayout(0, 10), Theme.SURFACE_ALT, 12, Theme.BORDER);
        summary.setBorder(new EmptyBorder(14, 16, 14, 16));
        JPanel top = Ui.transparentPanel(new BorderLayout());
        JPanel left = Ui.vertical();
        left.add(Ui.label(fee.getTitle(), 15f, java.awt.Font.BOLD, Theme.TEXT));
        if (fee.getRollNo() != null) {
            left.add(Ui.label(fee.getRollNo() + " · " + fee.getStudentName(), 12.5f, java.awt.Font.PLAIN, Theme.MUTED));
        }
        top.add(left, BorderLayout.WEST);
        JLabel amount = Ui.label(Ui.formatMoney(fee.getBalance()), 20f, java.awt.Font.BOLD, Theme.TEXT);
        top.add(amount, BorderLayout.EAST);
        summary.add(top, BorderLayout.CENTER);

        JPanel meta = Ui.transparentPanel(new BorderLayout());
        meta.add(Ui.label("Invoice amount: " + Ui.formatMoney(fee.getAmount())
                + (fee.getPaidAmount() != null && fee.getPaidAmount().signum() > 0
                ? "   ·   Already paid: " + Ui.formatMoney(fee.getPaidAmount()) : ""), 12f, java.awt.Font.PLAIN, Theme.TEXT_SECONDARY),
                BorderLayout.WEST);
        meta.add(Ui.label("Due " + Ui.formatDate(fee.getDueDate()), 12f, java.awt.Font.BOLD,
                "OVERDUE".equals(fee.getStatus()) ? Theme.DANGER : Theme.TEXT_SECONDARY), BorderLayout.EAST);
        summary.add(meta, BorderLayout.SOUTH);
        addWideComponent(summary, 0);
        addField("Payment method", method, 0, 1, 2);
        addWideComponent(note("After payment this invoice is marked <b>PAID</b> and the due amount is removed "
                + "from the student's outstanding balance."), 2);
    }

    public Fee paidFee() {
        return paid;
    }

    @Override
    protected boolean onSave() {
        if (fee == null || fee.getId() <= 0) {
            throw new AppException("Invoice is missing.");
        }
        if (fee.isPaid()) {
            throw new AppException("This invoice has already been paid.");
        }
        paid = service.pay(fee.getId(), (String) method.getSelectedItem());
        return true;
    }
}
