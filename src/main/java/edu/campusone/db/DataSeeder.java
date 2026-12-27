package edu.campusone.db;

import edu.campusone.service.StandardGradeScale;
import edu.campusone.service.StudentService;
import edu.campusone.service.TeacherService;
import edu.campusone.util.PasswordHasher;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Seeds a realistic, deterministic campus on first launch: 5 departments,
 * 8 faculty members, 14 students, 14 courses, registrations, marks, six weeks
 * of attendance, fee invoices and announcements.
 */
public final class DataSeeder {

    private DataSeeder() {
    }

    public static void seed() {
        Database.inTransaction(tx -> {
            // ---------------- Departments ----------------
            String[][] departments = {
                    {"CS", "Computer Science", "Main Campus · Block A", "Dr. Ayesha Khan"},
                    {"BBA", "Business Administration", "Main Campus · Block B", "Dr. Imran Sheikh"},
                    {"EE", "Electrical Engineering", "Main Campus · Block E", "Dr. Usman Tariq"},
                    {"MTH", "Mathematics", "Main Campus · Block M", "Dr. Nida Rehman"},
                    {"MED", "Media & Communication", "Main Campus · Block C", "Dr. Sara Javed"},
            };
            Map<String, Integer> deptIds = new HashMap<>();
            for (String[] d : departments) {
                int id = tx.insert("INSERT INTO departments (code, name, building, hod) VALUES (?, ?, ?, ?) RETURNING id",
                        d[0], d[1], d[2], d[3]);
                deptIds.put(d[0], id);
            }

            // ---------------- Portal accounts ----------------
            String adminHash = PasswordHasher.hash("Admin@123");
            int adminUserId = tx.insert(
                    "INSERT INTO users (email, password_hash, role, full_name) VALUES (?, ?, 'ADMIN', ?) RETURNING id",
                    "admin@campusone.edu", adminHash, "Dr. Kamran Siddiqui");

            // ---------------- Faculty ----------------
            String[][] teachers = {
                    {"T-1001", "Ayesha", "Khan", "ayesha.khan@campusone.edu", "+92-300-1111001", "CS", "Professor", "PhD Computer Science", "C-301", "2018-08-15", "ACTIVE"},
                    {"T-1002", "Bilal", "Ahmed", "bilal.ahmed@campusone.edu", "+92-300-1111002", "CS", "Associate Professor", "PhD Software Engineering", "C-214", "2019-09-02", "ACTIVE"},
                    {"T-1003", "Sana", "Malik", "sana.malik@campusone.edu", "+92-300-1111003", "CS", "Assistant Professor", "PhD Data Science", "C-219", "2021-01-11", "ACTIVE"},
                    {"T-1004", "Usman", "Tariq", "usman.tariq@campusone.edu", "+92-300-1111004", "EE", "Professor", "PhD Electrical Engineering", "E-108", "2017-02-20", "ACTIVE"},
                    {"T-1005", "Hira", "Fatima", "hira.fatima@campusone.edu", "+92-300-1111005", "BBA", "Lecturer", "MBA Finance", "B-204", "2022-08-01", "ACTIVE"},
                    {"T-1006", "Imran", "Sheikh", "imran.sheikh@campusone.edu", "+92-300-1111006", "BBA", "Associate Professor", "PhD Marketing", "B-212", "2018-03-12", "ACTIVE"},
                    {"T-1007", "Nida", "Rehman", "nida.rehman@campusone.edu", "+92-300-1111007", "MTH", "Professor", "PhD Applied Mathematics", "M-110", "2016-09-05", "ACTIVE"},
                    {"T-1008", "Zain", "Abbas", "zain.abbas@campusone.edu", "+92-300-1111008", "EE", "Lecturer", "MS Electrical Engineering", "E-114", "2023-01-09", "ACTIVE"},
            };
            Map<String, Integer> teacherIds = new HashMap<>();
            Map<String, Integer> teacherUserIds = new HashMap<>();
            for (String[] t : teachers) {
                String fullName = t[1] + " " + t[2];
                int userId = tx.insert(
                        "INSERT INTO users (email, password_hash, role, full_name) VALUES (?, ?, 'TEACHER', ?) RETURNING id",
                        t[3], TeacherService.DEFAULT_PASSWORD_HASH, fullName);
                int id = tx.insert(
                        "INSERT INTO teachers (user_id, employee_no, first_name, last_name, email, phone, department_id, "
                                + "designation, qualification, office, joining_date, status) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                        userId, t[0], t[1], t[2], t[3], t[4], deptIds.get(t[5]), t[6], t[7], t[8],
                        LocalDate.parse(t[9]), t[10]);
                teacherIds.put(t[0], id);
                teacherUserIds.put(t[0], userId);
            }

            // ---------------- Courses ----------------
            String[][] courses = {
                    {"CS-201", "Data Structures & Algorithms", "Arrays, linked lists, stacks, queues, trees, graphs, hashing and algorithm analysis with hands-on lab work.", "CS", "4", "45", "T-1001", "Monday", "09:00", "10:30", "C-201", "OPEN"},
                    {"CS-305", "Database Systems", "Relational modelling, SQL, normalization, transactions, indexing and database application development.", "CS", "4", "40", "T-1001", "Tuesday", "11:00", "12:30", "Lab-3", "OPEN"},
                    {"CS-411", "Artificial Intelligence", "Search, knowledge representation, machine learning foundations, reasoning and intelligent agents.", "CS", "4", "35", "T-1001", "Wednesday", "09:00", "10:30", "C-305", "OPEN"},
                    {"CS-220", "Object Oriented Programming", "Classes, inheritance, polymorphism, interfaces, exception handling and GUI development in Java.", "CS", "4", "50", "T-1002", "Tuesday", "09:00", "10:30", "C-112", "OPEN"},
                    {"CS-340", "Web Technologies", "Modern front-end and back-end web development, REST APIs, authentication and responsive interfaces.", "CS", "3", "40", "T-1003", "Thursday", "11:00", "12:30", "Lab-1", "OPEN"},
                    {"CS-350", "Operating Systems", "Processes, threads, scheduling, memory management, file systems and concurrency.", "CS", "4", "40", "T-1003", "Friday", "11:00", "12:30", "C-210", "OPEN"},
                    {"EE-210", "Digital Logic Design", "Boolean algebra, combinational and sequential circuits, HDL and digital system design.", "EE", "4", "45", "T-1004", "Monday", "11:00", "12:30", "E-104", "OPEN"},
                    {"EE-320", "Signals & Systems", "Continuous and discrete signals, Fourier and Laplace transforms, and linear time-invariant systems.", "EE", "4", "40", "T-1008", "Wednesday", "11:00", "12:30", "E-205", "OPEN"},
                    {"BBA-301", "Financial Management", "Corporate finance, capital budgeting, risk and return, and working capital decisions.", "BBA", "3", "55", "T-1005", "Tuesday", "13:00", "14:30", "B-301", "OPEN"},
                    {"BBA-305", "Marketing Analytics", "Customer insight, digital analytics, segmentation and data-driven marketing strategy.", "BBA", "3", "50", "T-1006", "Thursday", "09:00", "10:30", "B-210", "OPEN"},
                    {"MTH-201", "Linear Algebra", "Vector spaces, matrices, determinants, eigenvalues, diagonalization and applications.", "MTH", "3", "60", "T-1007", "Friday", "09:00", "10:30", "M-101", "OPEN"},
                    {"MTH-310", "Probability & Statistics", "Probability, random variables, distributions, estimation and hypothesis testing.", "MTH", "3", "50", "T-1007", "Monday", "13:00", "14:30", "M-204", "OPEN"},
                    {"MTH-320", "Numerical Methods", "Error analysis, root finding, interpolation, numerical integration and computational linear algebra.", "MTH", "3", "40", "T-1007", "Thursday", "13:00", "14:30", "M-206", "OPEN"},
            };
            Map<String, Integer> courseIds = new HashMap<>();
            Map<String, String> courseDays = new HashMap<>();
            Map<String, Integer> courseTeacherUserIds = new HashMap<>();
            for (String[] c : courses) {
                String teacherKey = c[6];
                int teacherId = teacherIds.get(teacherKey);
                int id = tx.insert(
                        "INSERT INTO courses (code, title, description, department_id, credit_hours, capacity, teacher_id, "
                                + "schedule_day, start_time, end_time, room, status) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                        c[0], c[1], c[2], deptIds.get(c[3]), Integer.parseInt(c[4]), Integer.parseInt(c[5]),
                        teacherId, c[7], LocalTime.parse(c[8]), LocalTime.parse(c[9]), c[10], c[11]);
                courseIds.put(c[0], id);
                courseDays.put(c[0], c[7]);
                courseTeacherUserIds.put(c[0], teacherUserIds.get(teacherKey));
            }

            // ---------------- Students ----------------
            String[][] students = {
                    {"SP23-BSCS-001", "Hamza", "Ali", "hamza.ali@campusone.edu", "+92-300-1234501", "Male", "2004-03-14", "CS", "BS Computer Science", "5", "2023 – 2027", "ACTIVE", "House 12, Street 4, Model Town, Lahore", "2023-09-01"},
                    {"SP23-BSCS-002", "Fatima", "Noor", "fatima.noor@campusone.edu", "+92-300-1234502", "Female", "2003-11-22", "CS", "BS Computer Science", "5", "2023 – 2027", "ACTIVE", "House 8, Block C, Johar Town, Lahore", "2023-09-01"},
                    {"SP24-BSCS-003", "Muhammad", "Zain", "muhammad.zain@campusone.edu", "+92-300-1234503", "Male", "2005-01-09", "CS", "BS Computer Science", "3", "2024 – 2028", "ACTIVE", "Flat 4B, Askari Villas, Lahore", "2024-09-01"},
                    {"SP23-BSCS-004", "Areeba", "Siddiqui", "areeba.siddiqui@campusone.edu", "+92-300-1234504", "Female", "2004-06-30", "CS", "BS Computer Science", "5", "2023 – 2027", "ACTIVE", "House 21, Gulberg III, Lahore", "2023-09-01"},
                    {"SP24-BEEE-005", "Ali", "Raza", "ali.raza@campusone.edu", "+92-300-1234505", "Male", "2005-04-18", "EE", "BS Electrical Engineering", "3", "2024 – 2028", "ACTIVE", "House 5, Wapda Town, Lahore", "2024-09-01"},
                    {"SP23-BBBA-006", "Zara", "Ahmed", "zara.ahmed@campusone.edu", "+92-300-1234506", "Female", "2004-02-05", "BBA", "Bachelor of Business Administration", "5", "2023 – 2027", "ACTIVE", "House 33, DHA Phase 5, Lahore", "2023-09-01"},
                    {"SP24-BSCS-007", "Usama", "Iqbal", "usama.iqbal@campusone.edu", "+92-300-1234507", "Male", "2005-08-27", "CS", "BS Computer Science", "3", "2024 – 2028", "ACTIVE", "House 17, Township, Lahore", "2024-09-01"},
                    {"SP23-BMTH-008", "Mahnoor", "Fatima", "mahnoor.fatima@campusone.edu", "+92-300-1234508", "Female", "2003-12-12", "MTH", "BS Mathematics", "5", "2023 – 2027", "ACTIVE", "House 9, Garden Town, Lahore", "2023-09-01"},
                    {"SP23-BEEE-009", "Hassan", "Raza", "hassan.raza@campusone.edu", "+92-300-1234509", "Male", "2003-07-19", "EE", "BS Electrical Engineering", "5", "2023 – 2027", "ACTIVE", "House 42, Cavalry Ground, Lahore", "2023-09-01"},
                    {"SP24-BBBA-010", "Ayesha", "Bibi", "ayesha.bibi@campusone.edu", "+92-300-1234510", "Female", "2005-05-03", "BBA", "Bachelor of Business Administration", "3", "2024 – 2028", "ACTIVE", "House 3, Faisal Town, Lahore", "2024-09-01"},
                    {"SP23-BSCS-011", "Talha", "Munir", "talha.munir@campusone.edu", "+92-300-1234511", "Male", "2004-09-21", "CS", "BS Computer Science", "5", "2023 – 2027", "ACTIVE", "House 15, Shadman Colony, Lahore", "2023-09-01"},
                    {"SP24-BMTH-012", "Iman", "Sajjad", "iman.sajjad@campusone.edu", "+92-300-1234512", "Female", "2005-02-16", "MTH", "BS Mathematics", "3", "2024 – 2028", "ACTIVE", "House 7, Iqbal Town, Lahore", "2024-09-01"},
                    {"SP24-BEEE-013", "Saad", "Ur Rehman", "saad.rehman@campusone.edu", "+92-300-1234513", "Male", "2004-10-10", "EE", "BS Electrical Engineering", "3", "2024 – 2028", "SUSPENDED", "House 19, Valencia Town, Lahore", "2024-09-01"},
                    {"SP23-BBBA-014", "Noor", "Ul Ain", "noor.ulain@campusone.edu", "+92-300-1234514", "Female", "2004-01-28", "BBA", "Bachelor of Business Administration", "5", "2023 – 2027", "ACTIVE", "House 26, Bahria Town, Lahore", "2023-09-01"},
            };
            Map<Integer, Integer> studentIds = new HashMap<>();
            Map<Integer, String> studentNames = new HashMap<>();
            for (int i = 0; i < students.length; i++) {
                String[] s = students[i];
                String fullName = s[1] + " " + s[2];
                int userId = tx.insert(
                        "INSERT INTO users (email, password_hash, role, full_name) VALUES (?, ?, 'STUDENT', ?) RETURNING id",
                        s[3], StudentService.DEFAULT_PASSWORD_HASH, fullName);
                int id = tx.insert(
                        "INSERT INTO students (user_id, roll_no, first_name, last_name, email, phone, gender, date_of_birth, "
                                + "department_id, program, semester, batch, status, address, admission_date) "
                                + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?) RETURNING id",
                        userId, s[0], s[1], s[2], s[3], s[4], s[5], LocalDate.parse(s[6]), deptIds.get(s[7]), s[8],
                        Integer.parseInt(s[9]), s[10], s[11], s[12], LocalDate.parse(s[13]));
                studentIds.put(i + 1, id);
                studentNames.put(i + 1, fullName);
            }

            // ---------------- Enrollments ----------------
            Object[][] enrollments = {
                    {1, "CS-201", 92.0, "COMPLETED"}, {1, "CS-220", 88.0, "COMPLETED"}, {1, "CS-305", 78.0, "ENROLLED"},
                    {1, "CS-411", 84.0, "ENROLLED"}, {1, "CS-340", null, "ENROLLED"}, {1, "MTH-310", null, "ENROLLED"},
                    {2, "CS-201", 86.0, "COMPLETED"}, {2, "CS-220", 83.0, "COMPLETED"}, {2, "CS-305", 85.0, "ENROLLED"},
                    {2, "CS-411", 91.0, "ENROLLED"}, {2, "CS-340", null, "ENROLLED"},
                    {3, "CS-201", 81.0, "ENROLLED"}, {3, "CS-220", 83.0, "ENROLLED"}, {3, "CS-340", null, "ENROLLED"},
                    {3, "CS-350", 70.0, "ENROLLED"},
                    {4, "CS-201", 82.0, "COMPLETED"}, {4, "CS-220", 79.0, "COMPLETED"}, {4, "CS-305", 71.0, "ENROLLED"},
                    {4, "CS-411", 77.0, "ENROLLED"}, {4, "CS-340", null, "ENROLLED"},
                    {5, "EE-210", 75.0, "ENROLLED"}, {5, "EE-320", 68.0, "ENROLLED"}, {5, "MTH-201", 72.0, "ENROLLED"},
                    {6, "BBA-301", 86.0, "ENROLLED"}, {6, "BBA-305", 88.0, "ENROLLED"}, {6, "CS-411", 80.0, "ENROLLED"},
                    {6, "MTH-310", null, "ENROLLED"},
                    {7, "CS-201", 74.0, "ENROLLED"}, {7, "CS-220", 77.0, "ENROLLED"}, {7, "CS-340", null, "ENROLLED"},
                    {7, "CS-350", 66.0, "ENROLLED"},
                    {8, "MTH-201", 90.0, "COMPLETED"}, {8, "MTH-310", 89.0, "ENROLLED"}, {8, "MTH-320", 84.0, "ENROLLED"},
                    {8, "BBA-305", 76.0, "ENROLLED"},
                    {9, "EE-210", 78.0, "COMPLETED"}, {9, "MTH-201", 73.0, "COMPLETED"}, {9, "EE-320", 81.0, "ENROLLED"},
                    {9, "BBA-301", 69.0, "ENROLLED"},
                    {10, "BBA-301", 74.0, "ENROLLED"}, {10, "BBA-305", 79.0, "ENROLLED"}, {10, "MTH-310", 61.0, "ENROLLED"},
                    {10, "MTH-201", 65.0, "ENROLLED"},
                    {11, "CS-201", 79.0, "COMPLETED"}, {11, "CS-220", 76.0, "COMPLETED"}, {11, "CS-305", 64.0, "ENROLLED"},
                    {11, "CS-411", 82.0, "ENROLLED"}, {11, "CS-340", null, "ENROLLED"},
                    {12, "MTH-201", 73.0, "ENROLLED"}, {12, "MTH-310", 73.0, "ENROLLED"}, {12, "MTH-320", 71.0, "ENROLLED"},
                    {13, "EE-210", 58.0, "ENROLLED"}, {13, "EE-320", null, "ENROLLED"}, {13, "MTH-201", null, "ENROLLED"},
                    {14, "BBA-301", 80.0, "ENROLLED"}, {14, "BBA-305", 85.0, "ENROLLED"}, {14, "MTH-201", 74.0, "ENROLLED"},
                    {14, "MTH-310", 77.0, "ENROLLED"},
            };

            record EnrollmentInfo(int enrollmentId, int studentNo, String courseCode) {
            }
            List<EnrollmentInfo> enrollmentInfos = new ArrayList<>();
            for (Object[] e : enrollments) {
                int studentNo = (Integer) e[0];
                String code = (String) e[1];
                Double marks = (Double) e[2];
                String status = (String) e[3];
                String grade = marks == null ? null : StandardGradeScale.INSTANCE.gradeFor(marks);
                int id = tx.insert(
                        "INSERT INTO enrollments (student_id, course_id, marks, grade, status) "
                                + "VALUES (?, ?, ?, ?, ?) RETURNING id",
                        studentIds.get(studentNo), courseIds.get(code),
                        marks == null ? null : BigDecimal.valueOf(marks), grade, status);
                enrollmentInfos.add(new EnrollmentInfo(id, studentNo, code));
            }

            // Keep the cached CGPA column consistent with the seeded marks.
            for (Map.Entry<Integer, Integer> entry : studentIds.entrySet()) {
                recalcCgpa(tx, entry.getValue());
            }

            // ---------------- Six weeks of attendance ----------------
            Map<String, List<LocalDate>> sessionsByCourse = new LinkedHashMap<>();
            LocalDate today = LocalDate.now();
            for (String[] c : courses) {
                DayOfWeek dow = DayOfWeek.valueOf(c[7].toUpperCase());
                LocalDate latest = today.with(TemporalAdjusters.previousOrSame(dow));
                if (!latest.isBefore(today)) {
                    latest = latest.minusWeeks(1);
                }
                List<LocalDate> dates = new ArrayList<>();
                for (int week = 0; week < 6; week++) {
                    dates.add(latest.minusWeeks(week));
                }
                sessionsByCourse.put(c[0], dates);
            }
            for (EnrollmentInfo info : enrollmentInfos) {
                List<LocalDate> dates = sessionsByCourse.get(info.courseCode());
                int courseHash = Math.abs(info.courseCode().hashCode() % 97);
                for (int k = 0; k < dates.size(); k++) {
                    int score = Math.floorMod(info.studentNo() * 17 + courseHash * 3 + k * 7 + 5, 23);
                    String status;
                    String remarks;
                    if (score == 0) {
                        status = "ABSENT";
                        remarks = "Missed the session";
                    } else if (score == 1) {
                        status = "LATE";
                        remarks = "Arrived 10 minutes late";
                    } else if (score == 2) {
                        status = "EXCUSED";
                        remarks = "Approved leave";
                    } else {
                        status = "PRESENT";
                        remarks = null;
                    }
                    tx.update(
                            "INSERT INTO attendance (enrollment_id, date, status, remarks, recorded_by) "
                                    + "VALUES (?, ?, ?, ?, ?) ON CONFLICT (enrollment_id, date) DO NOTHING",
                            info.enrollmentId(), dates.get(k), status, remarks,
                            courseTeacherUserIds.get(info.courseCode()));
                }
            }

            // ---------------- Fee invoices ----------------
            Set<Integer> tuitionPaid = Set.of(3, 5, 8, 11, 14);
            Set<Integer> hostelStudents = new HashSet<>(Set.of(4, 6, 8, 12, 13));
            for (int i = 1; i <= students.length; i++) {
                int studentId = studentIds.get(i);

                boolean tuitionIsPaid = tuitionPaid.contains(i);
                insertFee(tx, studentId, "Tuition Fee — Spring 2027", new BigDecimal("85000.00"),
                        today.plusDays(21), tuitionIsPaid,
                        tuitionIsPaid ? LocalDateTime.now().minusDays((i % 4) + 1) : null,
                        tuitionIsPaid ? "Bank Transfer" : null);

                boolean labIsPaid = (i == 1) || (i % 2 == 1);
                insertFee(tx, studentId, "Lab & Library Fee", new BigDecimal("12500.00"),
                        today.minusDays(10), labIsPaid,
                        labIsPaid ? LocalDateTime.now().minusDays(12) : null,
                        labIsPaid ? "Debit Card" : null);

                if (hostelStudents.contains(i)) {
                    boolean hostelIsPaid = i == 8;
                    insertFee(tx, studentId, "Hostel & Mess Charges", new BigDecimal("42000.00"),
                            today.plusDays(7), hostelIsPaid,
                            hostelIsPaid ? LocalDateTime.now().minusDays(2) : null,
                            hostelIsPaid ? "Mobile Wallet" : null);
                }

                if (i == 1) {
                    insertFee(tx, studentId, "Library Fine — Late Return", new BigDecimal("1500.00"),
                            today.minusDays(5), false, null, null);
                }
            }

            // ---------------- Announcements ----------------
            LocalDateTime now = LocalDateTime.now();
            insertAnnouncement(tx, adminUserId, "Spring 2027 Registration Now Open",
                    "Course registration for the Spring 2027 semester is now open for all continuing students. "
                            + "Review your degree plan, confirm your advisor clearance and enroll through the student portal "
                            + "before 15 January 2027. Seats are allocated on a first-come, first-served basis.",
                    "STUDENTS", "IMPORTANT", true, now.minusDays(1).minusHours(2));
            insertAnnouncement(tx, adminUserId, "Winter Break — Campus Schedule",
                    "The university will observe winter break from 25 December 2026 to 3 January 2027. "
                            + "Administrative offices will operate with limited staff during this period. "
                            + "The library will remain open from 10:00 AM to 5:00 PM for research scholars.",
                    "ALL", "IMPORTANT", true, now.minusDays(3).minusHours(1));
            insertAnnouncement(tx, adminUserId, "Faculty Meeting — Curriculum Review",
                    "All faculty members are invited to the semester-end curriculum review meeting on Monday, "
                            + "5 January 2027 at 2:00 PM in the Senate Hall. Department heads will present proposed "
                            + "course updates for the upcoming academic year.",
                    "TEACHERS", "NORMAL", false, now.minusDays(2).minusHours(4));
            insertAnnouncement(tx, adminUserId, "Scholarship Applications Extended",
                    "The deadline for merit and need-based scholarship applications has been extended to "
                            + "20 January 2027. Eligible students should upload supporting documents and submit the "
                            + "application through the student portal. Late applications will not be considered.",
                    "STUDENTS", "URGENT", false, now.minusDays(5).minusHours(3));
            insertAnnouncement(tx, adminUserId, "Campus Career Fair 2027",
                    "More than forty national and multinational companies will participate in the annual "
                            + "Campus Career Fair on 18 February 2027 at the Main Sports Complex. Final-year students "
                            + "are encouraged to bring printed CVs and dress in professional attire.",
                    "ALL", "NORMAL", false, now.minusDays(7).minusHours(5));
            insertAnnouncement(tx, adminUserId, "Library Extended Hours During Exams",
                    "The central library will remain open until midnight from 10 January 2027 to support students "
                            + "during the final examination period. Bring your student ID card for entry after 8:00 PM.",
                    "ALL", "NORMAL", false, now.minusDays(9));

            return null;
        });
    }

    private static void insertFee(Database.Tx tx, int studentId, String title, BigDecimal amount,
                                  LocalDate dueDate, boolean paid, LocalDateTime paidAt, String method) {
        String status;
        if (paid) {
            status = "PAID";
        } else if (dueDate.isBefore(LocalDate.now())) {
            status = "OVERDUE";
        } else {
            status = "PENDING";
        }
        tx.update(
                "INSERT INTO fees (student_id, title, amount, paid_amount, due_date, status, paid_at, payment_method) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?)",
                studentId, title, amount, paid ? amount : BigDecimal.ZERO, dueDate, status, paidAt, method);
    }

    private static void insertAnnouncement(Database.Tx tx, int postedBy, String title, String body, String audience,
                                           String priority, boolean pinned, LocalDateTime createdAt) {
        tx.update(
                "INSERT INTO announcements (title, body, audience, priority, pinned, posted_by, created_at) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?)",
                title, body, audience, priority, pinned, postedBy, createdAt);
    }

    private static void recalcCgpa(Database.Tx tx, int studentId) {
        List<Object[]> rows = tx.query(
                "SELECT e.grade, c.credit_hours FROM enrollments e JOIN courses c ON c.id = e.course_id "
                        + "WHERE e.student_id = ? AND e.status <> 'DROPPED' AND e.grade IS NOT NULL",
                rs -> new Object[]{rs.getString(1), rs.getInt(2)}, studentId);
        double points = 0.0;
        int credits = 0;
        for (Object[] row : rows) {
            points += StandardGradeScale.INSTANCE.gradePointFor((String) row[0]) * (Integer) row[1];
            credits += (Integer) row[1];
        }
        double cgpa = credits == 0 ? 0.0 : points / credits;
        BigDecimal rounded = BigDecimal.valueOf(cgpa).setScale(2, java.math.RoundingMode.HALF_UP);
        if (rounded.compareTo(new BigDecimal("4.00")) > 0) {
            rounded = new BigDecimal("4.00");
        }
        tx.update("UPDATE students SET cgpa = ? WHERE id = ?", rounded, studentId);
    }
}
