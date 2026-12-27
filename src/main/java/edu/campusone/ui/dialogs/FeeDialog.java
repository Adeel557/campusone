package edu.campusone.ui.dialogs;

import edu.campusone.exception.AppException;
import edu.campusone.model.Fee;
import edu.campusone.model.Student;
import edu.campusone.service.FeeService;
import edu.campusone.ui.Theme;
import edu.campusone.ui.Ui;
import edu.campusone.ui.components.FormDialog;
import edu.campusone.ui.components.Option;
import org.kordamp.ikonli.fontawesome5.FontAwesomeSolid;

import javax.swing.JComboBox;
import javax.swing.JTextField;
import java.awt.Window;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

/** Add / edit form for a fee invoice. */
public class FeeDialog extends FormDialog {

    private final FeeService service = new FeeService();
    private final Fee original;
    private Fee saved;

    private final JComboBox<Option<Integer>> student = Ui.combo();
    private final JTextField title = Ui.field("e.g. Tuition Fee — Spring 2027");
    private final JTextField amount = Ui.field("e.g. 85000");
    private final JTextField dueDate = Ui.field("YYYY-MM-DD");

    public FeeDialog(Window owner, Fee fee, List<Student> students) {
        super(owner, fee == null ? "Create invoice" : "Edit invoice",
                fee == null ? "Raise a new fee invoice against a student's account."
                        : "Update the invoice title, amount or due date. Payments already received are preserved.",
                FontAwesomeSolid.RECEIPT, Theme.PRIMARY, Theme.PRIMARY_SOFT, 600, fee == null ? "Create invoice" : "Save changes");
        this.original = fee;

        student.setPreferredSize(new java.awt.Dimension(520, 38));
        for (Student s : students) {
            student.addItem(Option.of(s.getId(), s.getRollNo() + " — " + s.getFullName()));
        }

        addField("Student", student, 0, 0, 2);
        addField("Invoice title", title, 0, 1, 2);
        addField("Amount (PKR)", amount, 0, 2);
        addField("Due date", dueDate, 1, 2);

        if (fee == null) {
            title.setText("Tuition Fee — Spring 2027");
            dueDate.setText(LocalDate.now().plusDays(21).toString());
            addWideComponent(note("The invoice becomes <b>Overdue</b> automatically if the due date passes before "
                    + "the full amount is paid."), 3);
        } else {
            selectOption(student, fee.getStudentId());
            student.setEnabled(false);
            title.setText(fee.getTitle());
            amount.setText(fee.getAmount() == null ? "" : fee.getAmount().stripTrailingZeros().toPlainString());
            dueDate.setText(fee.getDueDate() == null ? "" : fee.getDueDate().toString());
            addWideComponent(note("Paid so far: <b>" + Ui.formatMoney(fee.getPaidAmount()) + "</b> of "
                    + Ui.formatMoney(fee.getAmount()) + ". Status: <b>" + edu.campusone.ui.components.BadgeRenderer.pretty(fee.getStatus())
                    + "</b>. Lowering the amount below the paid total marks the invoice as paid."), 3);
        }
    }

    public Fee saved() {
        return saved;
    }

    @Override
    protected boolean onSave() {
        Fee f = original == null ? new Fee() : original;
        Integer studentId = selectedValue(student);
        if (studentId == null && original == null) {
            throw new AppException("Please select a student.");
        }
        if (original == null) {
            f.setStudentId(studentId);
        }
        f.setTitle(text(title));
        BigDecimal parsedAmount = parseMoney(text(amount), "Amount");
        if (parsedAmount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new AppException("Invoice amount must be greater than zero.");
        }
        f.setAmount(parsedAmount);
        f.setDueDate(parseDate(text(dueDate), "Due date", true));
        saved = service.save(f);
        return true;
    }
}
