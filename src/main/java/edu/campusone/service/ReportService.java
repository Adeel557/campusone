package edu.campusone.service;

import edu.campusone.exception.AppException;
import edu.campusone.model.Enrollment;
import edu.campusone.model.Fee;
import edu.campusone.model.Student;
import edu.campusone.ui.Ui;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

/**
 * Produces a polished, printable HTML transcript (HTML + CSS + a touch of
 * JavaScript) and a spreadsheet-friendly CSV export.
 */
public class ReportService {

    private static final DateTimeFormatter LONG_DATE = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter SHORT_DATE = DateTimeFormatter.ofPattern("dd MMM yyyy", Locale.ENGLISH);
    private static final GradeScale SCALE = StandardGradeScale.INSTANCE;

    public String buildTranscriptHtml(Student student, List<Enrollment> enrollments) {
        int gradedCredits = 0;
        double qualityPoints = 0.0;
        int completedCredits = 0;
        int inProgressCredits = 0;
        StringBuilder rows = new StringBuilder();

        for (Enrollment e : enrollments) {
            String grade = e.getGrade();
            String gradePoint = "—";
            if (grade != null) {
                double point = SCALE.gradePointFor(grade);
                gradePoint = String.format(Locale.ENGLISH, "%.1f", point);
                gradedCredits += e.getCreditHours();
                qualityPoints += point * e.getCreditHours();
            }
            if ("COMPLETED".equals(e.getStatus())) {
                completedCredits += e.getCreditHours();
            } else {
                inProgressCredits += e.getCreditHours();
            }
            String marks = e.getMarks() == null ? "—" : String.format(Locale.ENGLISH, "%.1f", e.getMarks());
            String statusLabel = "COMPLETED".equals(e.getStatus()) ? "Completed"
                    : e.getMarks() == null ? "In progress" : "In progress · Graded";
            String statusClass = "COMPLETED".equals(e.getStatus()) ? "done" : "current";
            String gradeClass = grade == null ? "muted" : "F".equals(grade) ? "fail" : "grade";
            rows.append("<tr>")
                    .append("<td class=\"code\">").append(esc(e.getCourseCode())).append("</td>")
                    .append("<td>").append(esc(e.getCourseTitle())).append("</td>")
                    .append("<td class=\"num\">").append(e.getCreditHours()).append("</td>")
                    .append("<td class=\"num\">").append(marks).append("</td>")
                    .append("<td class=\"num ").append(gradeClass).append("\">").append(esc(grade == null ? "—" : grade)).append("</td>")
                    .append("<td class=\"num\">").append(gradePoint).append("</td>")
                    .append("<td><span class=\"pill ").append(statusClass).append("\">").append(statusLabel).append("</span></td>")
                    .append("</tr>\n");
        }
        if (enrollments.isEmpty()) {
            rows.append("<tr><td colspan=\"7\" class=\"empty\">No course registrations found.</td></tr>");
        }

        double computedGpa = gradedCredits == 0 ? 0.0 : qualityPoints / gradedCredits;
        String standing = student.getCgpa() >= 3.5 ? "Dean's List Standing"
                : student.getCgpa() >= 2.0 ? "Good Academic Standing" : "Academic Support Recommended";
        String generatedOn = LocalDate.now().format(LONG_DATE);
        String dob = student.getDateOfBirth() == null ? "—" : student.getDateOfBirth().format(SHORT_DATE);

        StringBuilder html = new StringBuilder(16384);
        html.append("""
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>CampusOne Academic Transcript — """).append(esc(student.getRollNo())).append("""
                </title>
                <style>
                  :root { --ink:#0f172a; --muted:#64748b; --line:#e2e8f0; --brand:#4f46e5; --soft:#eef2ff; }
                  * { box-sizing:border-box; }
                  body { margin:0; padding:32px 16px 48px; background:#eef1f8; color:var(--ink);
                         font-family:"Segoe UI",Roboto,Helvetica,Arial,sans-serif; -webkit-print-color-adjust:exact; print-color-adjust:exact; }
                  .toolbar { max-width:900px; margin:0 auto 16px; display:flex; justify-content:space-between; align-items:center; gap:12px; }
                  .toolbar span { color:#475569; font-size:13px; font-weight:600; letter-spacing:.02em; }
                  .toolbar button { border:0; border-radius:10px; padding:11px 18px; background:var(--brand); color:#fff;
                                    font-weight:600; font-size:14px; cursor:pointer; box-shadow:0 6px 16px rgba(79,70,229,.25); }
                  .toolbar button:hover { background:#4338ca; }
                  .sheet { max-width:900px; margin:0 auto; background:#fff; border-radius:18px; overflow:hidden;
                           box-shadow:0 18px 50px rgba(15,23,42,.12); }
                  .banner { padding:34px 40px 30px; color:#fff; display:flex; justify-content:space-between; gap:24px;
                            background:linear-gradient(125deg,#312e81 0%,#4f46e5 55%,#7c3aed 100%); }
                  .brand { display:flex; align-items:center; gap:13px; }
                  .logo { width:44px; height:44px; border-radius:12px; background:rgba(255,255,255,.16); display:flex;
                          align-items:center; justify-content:center; font-weight:800; font-size:20px; border:1px solid rgba(255,255,255,.25); }
                  .brand-name { font-size:20px; font-weight:700; letter-spacing:-.01em; }
                  .brand-sub { font-size:11px; letter-spacing:.14em; text-transform:uppercase; color:#c7d2fe; margin-top:2px; }
                  .doc-title { text-align:right; }
                  .doc-title h1 { margin:0 0 5px; font-size:25px; letter-spacing:-.02em; }
                  .doc-title p { margin:0; color:#dbe3ff; font-size:12.5px; }
                  .content { padding:32px 40px 36px; }
                  .student { display:grid; grid-template-columns:1.2fr 1fr 1fr; gap:18px 28px; padding-bottom:24px;
                             border-bottom:1px solid var(--line); }
                  .student .name { grid-column:1 / -1; }
                  .label { font-size:10.5px; letter-spacing:.12em; text-transform:uppercase; color:var(--muted); font-weight:700; margin-bottom:4px; }
                  .value { font-size:14.5px; font-weight:600; color:var(--ink); }
                  .big { font-size:23px; font-weight:700; letter-spacing:-.02em; }
                  table { width:100%; border-collapse:collapse; margin-top:24px; }
                  th { text-align:left; font-size:10.5px; letter-spacing:.1em; text-transform:uppercase; color:#64748b;
                       padding:10px 10px; border-bottom:2px solid var(--line); background:#f8fafc; }
                  th:first-child { border-radius:8px 0 0 0; } th:last-child { border-radius:0 8px 0 0; }
                  td { padding:13px 10px; border-bottom:1px solid #eef2f7; font-size:13.5px; vertical-align:middle; }
                  td.code { font-weight:700; color:#3730a3; white-space:nowrap; }
                  .num { text-align:center; white-space:nowrap; }
                  .grade { font-weight:800; color:#4338ca; font-size:14.5px; } .fail { font-weight:800; color:#dc2626; }
                  .muted { color:#94a3b8; }
                  .empty { text-align:center; color:var(--muted); padding:28px; }
                  .pill { display:inline-block; padding:4px 10px; border-radius:999px; font-size:11px; font-weight:700; white-space:nowrap; }
                  .pill.done { background:#dcfce7; color:#15803d; } .pill.current { background:#e0e7ff; color:#3730a3; }
                  .summary { display:grid; grid-template-columns:repeat(4,1fr); gap:14px; margin-top:26px; }
                  .stat { border:1px solid var(--line); border-radius:13px; padding:16px 18px; background:#fbfcff; }
                  .stat .k { font-size:10.5px; letter-spacing:.1em; text-transform:uppercase; color:var(--muted); font-weight:700; }
                  .stat .v { font-size:24px; font-weight:800; letter-spacing:-.02em; margin-top:5px; color:#1e1b4b; }
                  .stat.primary { background:linear-gradient(135deg,#eef2ff,#f5f3ff); border-color:#c7d2fe; }
                  .stat.primary .v { color:#4338ca; }
                  .stat .s { font-size:11.5px; color:var(--muted); margin-top:3px; }
                  .scale { margin-top:26px; padding:18px 20px; background:#f8fafc; border-radius:13px; border:1px solid var(--line); }
                  .scale h3 { margin:0 0 10px; font-size:12px; text-transform:uppercase; letter-spacing:.1em; color:#475569; }
                  .scale-row { display:flex; flex-wrap:wrap; gap:8px 18px; color:#475569; font-size:12.5px; }
                  .scale-row b { color:#0f172a; }
                  .note { margin-top:20px; font-size:11.5px; color:#94a3b8; line-height:1.6; }
                  .footer { margin-top:24px; padding-top:16px; border-top:1px solid var(--line); display:flex;
                            justify-content:space-between; color:#94a3b8; font-size:11.5px; }
                  @media (max-width:720px) { .banner,.content { padding:24px; } .student,.summary { grid-template-columns:1fr 1fr; } .doc-title { text-align:left; } .banner { flex-direction:column; } }
                  @media print { body { background:#fff; padding:0; } .toolbar { display:none; } .sheet { box-shadow:none; border-radius:0; max-width:none; } @page { size:A4; margin:10mm; } }
                </style>
                </head>
                <body>
                <div class="toolbar">
                  <span>CampusOne · Official transcript preview</span>
                  <button id="printBtn" type="button">Print / Save as PDF</button>
                </div>
                <main class="sheet">
                  <section class="banner">
                    <div class="brand">
                      <div class="logo">C</div>
                      <div>
                        <div class="brand-name">CampusOne</div>
                        <div class="brand-sub">Office of the Registrar</div>
                      </div>
                    </div>
                    <div class="doc-title">
                      <h1>Academic Transcript</h1>
                      <p>Issued """).append(esc(generatedOn)).append("</p></div>")
                .append("""
                  </section>
                  <section class="content">
                    <div class="student">
                      <div class="name">
                        <div class="label">Student</div>
                        <div class="big">""").append(esc(student.getFullName())).append("</div></div>")
                .append("<div><div class=\"label\">Roll Number</div><div class=\"value\">").append(esc(student.getRollNo())).append("</div></div>")
                .append("<div><div class=\"label\">Department</div><div class=\"value\">").append(esc(orDash(student.getDepartmentName()))).append("</div></div>")
                .append("<div><div class=\"label\">Program</div><div class=\"value\">").append(esc(orDash(student.getProgram()))).append("</div></div>")
                .append("<div><div class=\"label\">Semester / Batch</div><div class=\"value\">Semester ").append(student.getSemester()).append(" · ").append(esc(orDash(student.getBatch()))).append("</div></div>")
                .append("<div><div class=\"label\">Date of Birth</div><div class=\"value\">").append(esc(dob)).append("</div></div>")
                .append("<div><div class=\"label\">Portal Email</div><div class=\"value\">").append(esc(student.getEmail())).append("</div></div>")
                .append("""
                    </div>
                    <table>
                      <thead><tr><th>Code</th><th>Course Title</th><th class="num">Credits</th><th class="num">Marks</th><th class="num">Grade</th><th class="num">Points</th><th>Status</th></tr></thead>
                      <tbody>
                """).append(rows).append("""
                      </tbody>
                    </table>
                    <div class="summary">
                      <div class="stat primary"><div class="k">Cumulative GPA</div><div class="v">""").append(String.format(Locale.ENGLISH, "%.2f", student.getCgpa())).append("""
                      </div><div class="s">out of 4.00</div></div>
                      <div class="stat"><div class="k">Graded Credits</div><div class="v">""").append(gradedCredits).append("""
                      </div><div class="s">across all graded courses</div></div>
                      <div class="stat"><div class="k">Completed Credits</div><div class="v">""").append(completedCredits).append("""
                      </div><div class="s">""").append(inProgressCredits).append("""
                       in progress</div></div>
                      <div class="stat"><div class="k">Computed GPA</div><div class="v">""").append(String.format(Locale.ENGLISH, "%.2f", computedGpa)).append("""
                      </div><div class="s">from graded credits</div></div>
                    </div>
                    <div class="scale">
                      <h3>Grading Scale &amp; Standing</h3>
                      <div class="scale-row">
                        <span><b>A</b> 90–100 (4.0)</span><span><b>A-</b> 85–89 (3.7)</span><span><b>B+</b> 80–84 (3.3)</span>
                        <span><b>B</b> 75–79 (3.0)</span><span><b>B-</b> 70–74 (2.7)</span><span><b>C+</b> 65–69 (2.3)</span>
                        <span><b>C</b> 60–64 (2.0)</span><span><b>C-</b> 55–59 (1.7)</span><span><b>D</b> 50–54 (1.0)</span>
                        <span><b>F</b> below 50 (0.0)</span>
                      </div>
                    </div>
                    <p class="note">Academic standing: <strong>""").append(esc(standing)).append("""
                    </strong>. This transcript is generated electronically from CampusOne records. Coursework marked “In progress” is not yet complete and may change. CGPA is weighted by course credit hours.</p>
                    <div class="footer">
                      <span>CampusOne University Management Suite</span>
                      <span>Ref: TR-""").append(esc(student.getRollNo())).append("-").append(LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE)).append("""
                      </span>
                    </div>
                  </section>
                </main>
                <script>
                  document.getElementById('printBtn').addEventListener('click', function () { window.print(); });
                </script>
                </body>
                </html>
                """);
        return html.toString();
    }

    public File exportTranscriptHtml(Student student, List<Enrollment> enrollments, File file) {
        try {
            Files.writeString(file.toPath(), buildTranscriptHtml(student, enrollments), StandardCharsets.UTF_8);
            return file;
        } catch (IOException ex) {
            throw new AppException("Could not save the transcript: " + ex.getMessage(), ex);
        }
    }

    public File exportTranscriptCsv(Student student, List<Enrollment> enrollments, File file) {
        StringBuilder csv = new StringBuilder();
        csv.append("Course Code,Course Title,Credit Hours,Marks,Grade,Grade Point,Status\n");
        for (Enrollment e : enrollments) {
            double point = e.getGrade() == null ? 0.0 : SCALE.gradePointFor(e.getGrade());
            csv.append(csv(e.getCourseCode())).append(',')
                    .append(csv(e.getCourseTitle())).append(',')
                    .append(e.getCreditHours()).append(',')
                    .append(e.getMarks() == null ? "" : String.format(Locale.ENGLISH, "%.2f", e.getMarks())).append(',')
                    .append(csv(e.getGrade() == null ? "" : e.getGrade())).append(',')
                    .append(e.getGrade() == null ? "" : String.format(Locale.ENGLISH, "%.1f", point)).append(',')
                    .append(csv(e.getStatus())).append('\n');
        }
        csv.append("\nStudent,").append(csv(student.getFullName())).append('\n');
        csv.append("Roll Number,").append(csv(student.getRollNo())).append('\n');
        csv.append("CGPA,").append(String.format(Locale.ENGLISH, "%.2f", student.getCgpa())).append('\n');
        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
            return file;
        } catch (IOException ex) {
            throw new AppException("Could not save the CSV file: " + ex.getMessage(), ex);
        }
    }

    private static String esc(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;").replace("\n", "<br>");
    }

    private static String orDash(String text) {
        return text == null || text.isBlank() ? "—" : text;
    }

    private static String csv(String text) {
        String value = text == null ? "" : text;
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    /** Builds a standalone printable HTML + CSS + JS payment receipt / invoice summary. */
    public String buildFeeReceiptHtml(Fee fee) {
        String statusText = fee.isPaid() ? "PAID" : "OVERDUE".equals(fee.getStatus()) ? "OVERDUE" : "PENDING";
        String badgeBg = fee.isPaid() ? "#dcfce7" : "OVERDUE".equals(fee.getStatus()) ? "#fee2e2" : "#fef3c7";
        String badgeFg = fee.isPaid() ? "#15803d" : "OVERDUE".equals(fee.getStatus()) ? "#b91c1c" : "#b45309";
        String issuedOn = LocalDate.now().format(LONG_DATE);
        String paidOn = fee.getPaidAt() == null ? "—" : fee.getPaidAt().format(DateTimeFormatter.ofPattern("dd MMM yyyy · h:mm a", Locale.ENGLISH));
        String dueOn = fee.getDueDate() == null ? "—" : fee.getDueDate().format(SHORT_DATE);
        String refNo = String.format(Locale.ENGLISH, "INV-%05d-%s", fee.getId(),
                LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE));

        return """
                <!DOCTYPE html>
                <html lang="en">
                <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>CampusOne Fee Receipt — """ + esc(refNo) + """
                </title>
                <style>
                  :root { --ink:#0f172a; --muted:#64748b; --line:#e2e8f0; --brand:#4f46e5; }
                  * { box-sizing:border-box; }
                  body { margin:0; padding:32px 16px 48px; background:#eef1f8; color:var(--ink);
                         font-family:"Segoe UI",Roboto,Helvetica,Arial,sans-serif; -webkit-print-color-adjust:exact; print-color-adjust:exact; }
                  .toolbar { max-width:760px; margin:0 auto 16px; display:flex; justify-content:space-between; align-items:center; }
                  .toolbar span { color:#475569; font-size:13px; font-weight:600; }
                  .toolbar button { border:0; border-radius:10px; padding:11px 18px; background:var(--brand); color:#fff;
                                    font-weight:600; font-size:14px; cursor:pointer; box-shadow:0 6px 16px rgba(79,70,229,.25); }
                  .toolbar button:hover { background:#4338ca; }
                  .sheet { max-width:760px; margin:0 auto; background:#fff; border-radius:18px; overflow:hidden;
                           box-shadow:0 18px 50px rgba(15,23,42,.12); }
                  .banner { padding:32px 38px; color:#fff; display:flex; justify-content:space-between; align-items:center;
                            background:linear-gradient(125deg,#1e1b4b 0%,#4f46e5 60%,#0d9488 100%); }
                  .brand { display:flex; align-items:center; gap:13px; }
                  .logo { width:44px; height:44px; border-radius:12px; background:rgba(255,255,255,.16); display:flex;
                          align-items:center; justify-content:center; font-weight:800; font-size:20px; border:1px solid rgba(255,255,255,.25); }
                  .brand-name { font-size:20px; font-weight:700; }
                  .brand-sub { font-size:11px; letter-spacing:.14em; text-transform:uppercase; color:#c7d2fe; margin-top:2px; }
                  .doc-title { text-align:right; }
                  .doc-title h1 { margin:0 0 4px; font-size:24px; }
                  .doc-title p { margin:0; font-size:12.5px; color:#dbe3ff; }
                  .content { padding:30px 38px 34px; }
                  .top-row { display:flex; justify-content:space-between; align-items:center; padding-bottom:20px; border-bottom:1px solid var(--line); }
                  .badge { display:inline-block; padding:6px 14px; border-radius:999px; font-size:12px; font-weight:800;
                           letter-spacing:.06em; background:""" + badgeBg + "; color:" + badgeFg + """
                ; }
                  .grid { display:grid; grid-template-columns:1fr 1fr; gap:18px 24px; padding:22px 0; border-bottom:1px solid var(--line); }
                  .label { font-size:10.5px; letter-spacing:.12em; text-transform:uppercase; color:var(--muted); font-weight:700; margin-bottom:4px; }
                  .value { font-size:14.5px; font-weight:600; color:var(--ink); }
                  table { width:100%; border-collapse:collapse; margin-top:22px; }
                  th { text-align:left; font-size:10.5px; letter-spacing:.1em; text-transform:uppercase; color:#64748b;
                       padding:10px 12px; background:#f8fafc; border-bottom:2px solid var(--line); }
                  td { padding:14px 12px; font-size:14px; border-bottom:1px solid #eef2f7; }
                  .num { text-align:right; font-variant-numeric:tabular-nums; }
                  .total-box { margin-top:20px; margin-left:auto; max-width:310px; background:#f8fafc; border:1px solid var(--line);
                               border-radius:12px; padding:16px 18px; }
                  .total-line { display:flex; justify-content:space-between; font-size:13.5px; margin-bottom:8px; color:#475569; }
                  .total-line.final { margin:10px 0 0; padding-top:10px; border-top:1px solid var(--line);
                                      font-size:16px; font-weight:800; color:var(--ink); }
                  .footer { margin-top:28px; padding-top:16px; border-top:1px solid var(--line); display:flex;
                            justify-content:space-between; color:#94a3b8; font-size:11.5px; }
                  @media print { body { background:#fff; padding:0; } .toolbar { display:none; } .sheet { box-shadow:none; border-radius:0; max-width:none; } @page { size:A4; margin:12mm; } }
                </style>
                </head>
                <body>
                <div class="toolbar">
                  <span>CampusOne · Official fee receipt</span>
                  <button id="printBtn" type="button">Print / Save as PDF</button>
                </div>
                <main class="sheet">
                  <section class="banner">
                    <div class="brand">
                      <div class="logo">C</div>
                      <div>
                        <div class="brand-name">CampusOne</div>
                        <div class="brand-sub">Office of Finance &amp; Accounts</div>
                      </div>
                    </div>
                    <div class="doc-title">
                      <h1>""" + (fee.isPaid() ? "Payment Receipt" : "Fee Invoice") + """
                </h1>
                      <p>Issued """ + esc(issuedOn) + """
                </p>
                    </div>
                  </section>
                  <section class="content">
                    <div class="top-row">
                      <div>
                        <div class="label">Reference Number</div>
                        <div class="value">""" + esc(refNo) + """
                </div>
                      </div>
                      <span class="badge">""" + esc(statusText) + """
                </span>
                    </div>
                    <div class="grid">
                      <div><div class="label">Student Name</div><div class="value">""" + esc(orDash(fee.getStudentName())) + """
                </div></div>
                      <div><div class="label">Roll Number</div><div class="value">""" + esc(orDash(fee.getRollNo())) + """
                </div></div>
                      <div><div class="label">Due Date</div><div class="value">""" + esc(dueOn) + """
                </div></div>
                      <div><div class="label">Payment Method</div><div class="value">""" + esc(orDash(fee.getPaymentMethod())) + """
                </div></div>
                      <div><div class="label">Paid On</div><div class="value">""" + esc(paidOn) + """
                </div></div>
                      <div><div class="label">Generated By</div><div class="value">CampusOne Desktop Portal</div></div>
                    </div>
                    <table>
                      <thead><tr><th>Description</th><th class="num">Amount</th></tr></thead>
                      <tbody>
                        <tr><td>""" + esc(fee.getTitle()) + """
                </td><td class="num"><strong>""" + esc(Ui.formatMoney(fee.getAmount())) + """
                </strong></td></tr>
                      </tbody>
                    </table>
                    <div class="total-box">
                      <div class="total-line"><span>Total billed</span><span>""" + esc(Ui.formatMoney(fee.getAmount())) + """
                </span></div>
                      <div class="total-line"><span>Amount paid</span><span>""" + esc(Ui.formatMoney(fee.getPaidAmount())) + """
                </span></div>
                      <div class="total-line final"><span>Balance due</span><span>""" + esc(Ui.formatMoney(fee.getBalance())) + """
                </span></div>
                    </div>
                    <div class="footer">
                      <span>CampusOne University Management Suite</span>
                      <span>Electronic record — no signature required</span>
                    </div>
                  </section>
                </main>
                <script>
                  document.getElementById('printBtn').addEventListener('click', function () { window.print(); });
                </script>
                </body>
                </html>
                """;
    }

    public File exportFeeReceiptHtml(Fee fee, File file) {
        try {
            Files.writeString(file.toPath(), buildFeeReceiptHtml(fee), StandardCharsets.UTF_8);
            return file;
        } catch (IOException ex) {
            throw new AppException("Could not save the receipt: " + ex.getMessage(), ex);
        }
    }

    /** Exports a list of students to a spreadsheet-friendly CSV file. */
    public File exportStudentsCsv(List<Student> students, File file) {
        StringBuilder csv = new StringBuilder();
        csv.append("Roll No,First Name,Last Name,Email,Phone,Department,Program,Semester,Batch,CGPA,Status,Admission Date\n");
        for (Student s : students) {
            csv.append(csv(s.getRollNo())).append(',')
                    .append(csv(s.getFirstName())).append(',')
                    .append(csv(s.getLastName())).append(',')
                    .append(csv(s.getEmail())).append(',')
                    .append(csv(s.getPhone())).append(',')
                    .append(csv(s.getDepartmentCode())).append(',')
                    .append(csv(s.getProgram())).append(',')
                    .append(s.getSemester()).append(',')
                    .append(csv(s.getBatch())).append(',')
                    .append(String.format(Locale.ENGLISH, "%.2f", s.getCgpa())).append(',')
                    .append(csv(s.getStatus())).append(',')
                    .append(csv(s.getAdmissionDate() == null ? "" : s.getAdmissionDate().toString())).append('\n');
        }
        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
            return file;
        } catch (IOException ex) {
            throw new AppException("Could not save students CSV: " + ex.getMessage(), ex);
        }
    }

    /** Exports a list of fee invoices to a spreadsheet-friendly CSV file. */
    public File exportFeesCsv(List<Fee> fees, File file) {
        StringBuilder csv = new StringBuilder();
        csv.append("Invoice ID,Title,Roll No,Student,Amount (PKR),Paid (PKR),Balance (PKR),Due Date,Status,Payment Method\n");
        for (Fee f : fees) {
            csv.append(f.getId()).append(',')
                    .append(csv(f.getTitle())).append(',')
                    .append(csv(f.getRollNo())).append(',')
                    .append(csv(f.getStudentName())).append(',')
                    .append(f.getAmount() == null ? "0.00" : f.getAmount().toPlainString()).append(',')
                    .append(f.getPaidAmount() == null ? "0.00" : f.getPaidAmount().toPlainString()).append(',')
                    .append(f.getBalance() == null ? "0.00" : f.getBalance().toPlainString()).append(',')
                    .append(csv(f.getDueDate() == null ? "" : f.getDueDate().toString())).append(',')
                    .append(csv(f.getStatus())).append(',')
                    .append(csv(f.getPaymentMethod())).append('\n');
        }
        try {
            Files.writeString(file.toPath(), csv.toString(), StandardCharsets.UTF_8);
            return file;
        } catch (IOException ex) {
            throw new AppException("Could not save invoices CSV: " + ex.getMessage(), ex);
        }
    }
}
