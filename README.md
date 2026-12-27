<div align="center">

# CampusOne

**University Campus Management System**

[![Java](https://img.shields.io/badge/Java-17%2B-ED8B00?style=flat-square&logo=openjdk&logoColor=white)](https://openjdk.org/)
[![UI](https://img.shields.io/badge/UI-Java%20Swing%20%2B%20FlatLaf%203.5.4-6C63FF?style=flat-square)](#tech-stack)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-14%2B-4169E1?style=flat-square&logo=postgresql&logoColor=white)](https://www.postgresql.org/)
[![Release](https://img.shields.io/badge/Release-v1.0.0-2EA44F?style=flat-square&logo=github&logoColor=white)](https://github.com/Adeel557/campusone/releases/tag/v1.0.0)
[![License](https://img.shields.io/badge/License-MIT-yellow?style=flat-square)](LICENSE)

A desktop **University Campus Management System** with three role-based portals — **Administrator**, **Faculty**, and **Student** — built with **Java Swing**, **FlatLaf**, and **PostgreSQL**.

[Download](#download) · [Screenshots](#screenshots) · [Key Features](#key-features) · [Tech Stack](#tech-stack) · [Run from Source](#getting-started-run-from-source)

</div>

---

## Download

<p align="center">
  <a href="https://github.com/Adeel557/campusone/releases/download/v1.0.0/CampusOne-Setup-1.0.0.exe">
    <img src="https://img.shields.io/badge/Download-CampusOne%20v1.0.0%20for%20Windows-6C63FF?style=for-the-badge" alt="Download CampusOne v1.0.0 for Windows">
  </a>
</p>

| | |
| :--- | :--- |
| **Installer** | [`CampusOne-Setup-1.0.0.exe`](https://github.com/Adeel557/campusone/releases/download/v1.0.0/CampusOne-Setup-1.0.0.exe) |
| **Version** | v1.0.0 |
| **Platform** | Windows |
| **Size** | ~35.8 MB |
| **Release notes** | [CampusOne v1.0.0 — Windows Installer](https://github.com/Adeel557/campusone/releases/tag/v1.0.0) |

<details>
<summary><strong>SHA-256 checksum</strong></summary>

```text
A6A4885D418FECAFA86CBC93E46EC075478B8F9DF77A07C52FCFEA23ADACA884
```

</details>

Prefer to build and run it yourself? Jump to [Getting Started (Run from Source)](#getting-started-run-from-source).

---

## Screenshots

| Sign in | Administrator dashboard |
| :---: | :---: |
| ![CampusOne sign-in screen](docs/screenshots/login.png) | ![Administrator dashboard](docs/screenshots/admin-dashboard.png) |
| **Faculty dashboard** | **Student dashboard** |
| ![Faculty dashboard](docs/screenshots/teacher-dashboard.png) | ![Student dashboard](docs/screenshots/student-dashboard.png) |

---

## Key Features

- **Three role-based portals** — separate, permission-aware workspaces for Administrators, Faculty, and Students behind a single secure sign-in.
- **Live dashboards** — KPI cards, department and grade-distribution bar charts, fee-collection and grading-progress donut charts, recent activity, and quick actions, all backed by live PostgreSQL queries.
- **Full campus management** — create, edit, search, filter, and delete departments, students, faculty, courses, enrollments, announcements, and fee invoices.
- **Enrollment & grading engine** — registration validated against student status, course status, duplicates, and seat capacity; marks from 0–100 convert to letter grades and automatically recalculate CGPA.
- **Attendance tracking** — per-course, per-date attendance with `PRESENT`, `ABSENT`, `LATE`, and `EXCUSED` statuses, remarks, and transactional batch saves.
- **Finance workflows** — invoices, payments, outstanding and overdue KPIs, simulated online payments, and printable fee receipts.
- **Printable reports & exports** — standalone, print-ready HTML/CSS/JS transcripts and receipts (print or save as PDF), plus CSV exports for students, invoices, and grades.
- **Local-first PostgreSQL** — a one-click launcher provisions an isolated project-local PostgreSQL cluster on port `5433`, applies the schema, and seeds a realistic demo campus on first run. No manual SQL required.
- **Security-minded** — salted PBKDF2-HMAC-SHA256 password hashing, prepared statements everywhere, transactional multi-step writes, and no hard-coded production credentials.

### Administrator portal

- **Dashboard** — students, faculty, courses, and active-enrollment KPIs; students-by-department and fee-collection charts; recent admissions; quick actions.
- **Departments** — full CRUD with live counts of students, faculty, and courses per department.
- **Students & Faculty** — searchable, filterable directories with add/edit/delete; creating a student or faculty member also provisions their linked portal login.
- **Courses** — full catalog CRUD with schedule, room, instructor, capacity, and status, plus a course roster view.
- **Enrollments** — register students with capacity and status validation, edit marks and status with automatic grade/CGPA updates, or drop a course.
- **Announcements** — publish notices for Everyone, Students, Faculty, or Admins; set `NORMAL`, `IMPORTANT`, or `URGENT` priority; pin, edit, or delete.
- **Finance** — create and edit invoices, track billed/collected/outstanding/overdue totals, record payments, print HTML receipts, and export data to CSV.

### Faculty portal

- **Dashboard** — assigned courses, student count, attendance rate, graded entries, grade-distribution chart, and grading-progress chart.
- **My Courses** — visual course cards with schedule, room, and seat counts, with direct links to the gradebook and roster.
- **Gradebook** — enter, update, or clear marks (0–100) with a live letter-grade preview and automatic student CGPA recalculation.
- **Attendance** — pick a course and date, mark students inline, add remarks, mark everyone present, and save the session atomically.
- **Announcements** — searchable feed of notices targeted to Faculty and Everyone, pinned items first.

### Student portal

- **Dashboard** — CGPA, credits, attendance rate, outstanding dues, per-course attendance chart, today's classes, and recent results.
- **My Courses** — registered courses plus a self-service catalog for enrolling in open courses and dropping ungraded ones.
- **Grades & Transcript** — complete academic record with CGPA standing, printable HTML transcript export, and CSV export.
- **Attendance** — per-course summaries with Good / Warning / At Risk standing and session-by-session history.
- **Timetable** — weekly Monday–Saturday schedule highlighting today's classes.
- **Announcements** — searchable feed of notices for Students and Everyone.
- **Finance** — invoice tracking, simulated online payment, and printable HTML receipts.

---

## Tech Stack

| Layer | Technology |
| :--- | :--- |
| **Language** | Java 17+ (developed and verified with OpenJDK 21.0.12 LTS) |
| **Desktop UI** | Java Swing with **FlatLaf 3.5.4** (Flat Light look and feel) |
| **Icons** | Ikonli 12.3.1 (FontAwesome 5 pack) |
| **Database** | PostgreSQL 14+ (local cluster created with PostgreSQL 18) |
| **Data access** | JDBC via PostgreSQL JDBC Driver 42.7.4 — plain SQL, `PreparedStatement` only |
| **Charts** | Custom-painted Swing 2D charts (`BarChartPanel`, `DonutChartPanel`) — no charting library |
| **Reports** | Standalone HTML/CSS/JS documents generated by `ReportService` |
| **Build** | Plain `javac` driven by `build.bat` — no Maven or Gradle; dependencies are vendored in `lib/` |
| **Packaging** | Windows installer (Inno Setup) published on GitHub Releases |
| **Authentication** | PBKDF2-HMAC-SHA256, 120,000 iterations, random 16-byte salt per password |

### Architecture highlights

| Area | Implementation |
| :--- | :--- |
| **Layered design** | `model` → `db` → `service` → `ui`, with dedicated `ui/admin`, `ui/teacher`, `ui/student`, `ui/components`, and `ui/dialogs` packages. |
| **OOP foundations** | Abstract `Person` extended by `Student`, `Teacher`, and `Admin`; abstract `FormDialog`; generic `Manageable<T>` services, `SimpleTableModel<T>`, `Option<T>`, and `Database.query<T>()` / `inTransaction<T>()`. |
| **Data integrity** | 9 normalized tables with foreign keys, `CHECK` constraints, `UNIQUE` constraints, and indexes; multi-step operations run inside transactions. |
| **Error handling** | `AppException` translates PostgreSQL SQLState codes (`08*` connection failures, `23505` unique violations, `23503` foreign-key violations) into user-friendly messages. |
| **Responsiveness** | Database health checks, PBKDF2 verification, and login run off the Swing Event Dispatch Thread via `SwingWorker`. |
| **Password storage** | Passwords are stored only as `pbkdf2$iterations$salt$hash` strings and compared in constant time with `MessageDigest.isEqual`. |

---

## Project Structure

```text
campusone/
├── CampusOne.bat               # One-click launcher: start DB → build if needed → open GUI
├── run.bat                     # Same as CampusOne.bat, keeping the console visible for logs
├── build.bat                   # Compiles src/main/java with javac against lib/*
├── start-db.bat / stop-db.bat  # Start / stop the project-local PostgreSQL cluster
├── docs/
│   └── screenshots/            # README screenshots (login, admin, teacher, student)
├── lib/                        # Vendored dependencies (no Maven/Gradle needed)
│   ├── flatlaf-3.5.4.jar
│   ├── ikonli-*-12.3.1.jar
│   └── postgresql-42.7.4.jar
├── scripts/
│   ├── start-db.ps1            # Bootstraps the .localdb PostgreSQL cluster on port 5433
│   └── stop-db.ps1             # Cleanly stops the local cluster
└── src/main/
    ├── java/edu/campusone/
    │   ├── Main.java           # Entry point: theme, schema init, login window
    │   ├── config/             # AppConfig — system properties, env vars, db.properties, defaults
    │   ├── db/                 # Database helper, SchemaManager, DataSeeder
    │   ├── exception/          # AppException
    │   ├── model/              # Person, Student, Teacher, Admin, Course, Enrollment, ...
    │   ├── service/            # Auth, Student, Teacher, Course, Enrollment, Attendance, Fee, Report, ...
    │   ├── ui/
    │   │   ├── admin/          # Administrator pages
    │   │   ├── teacher/        # Faculty pages
    │   │   ├── student/        # Student pages
    │   │   ├── components/     # StatCard, BarChartPanel, DonutChartPanel, FormDialog, ...
    │   │   └── dialogs/        # CRUD and workflow dialogs
    │   └── util/               # PasswordHasher (PBKDF2-HMAC-SHA256)
    └── resources/
        └── db/schema.sql       # PostgreSQL DDL — 9 tables, constraints, and indexes
```

> `.localdb/`, `target/`, and local `db.properties` are generated on your machine and are excluded by `.gitignore`.

---

## Getting Started (Run from Source)

### Prerequisites

- **Windows 10/11** — the launchers are `.bat` scripts backed by PowerShell.
- **JDK 17 or newer** — `java` and `javac` available on `PATH` (verified with OpenJDK 21).
- **PostgreSQL 14+** — the scripts look for `pg_ctl.exe` in `C:\Program Files\PostgreSQL\<version>\bin`, then on `PATH`, then in `%PG_BIN%`.

No Maven/Gradle or internet connection is required to build: every Java dependency is committed in `lib/`.

### Launch

```powershell
git clone https://github.com/Adeel557/campusone.git
cd campusone
.\CampusOne.bat
```

You can also double-click **`CampusOne.bat`**, or run **`run.bat`** if you want to keep the console window open and see logs.

On first launch the scripts and application automatically:

1. Initialize an isolated PostgreSQL cluster inside `.localdb/` and start it on `localhost:5433` (your existing PostgreSQL server, if any, is not touched).
2. Compile the sources into `target/classes/` if they are not built yet.
3. Apply `src/main/resources/db/schema.sql` and seed a demo campus — 5 departments, 8 faculty, 14 students, 14 courses, plus enrollments, marks, six weeks of attendance, fee invoices, and announcements.
4. Open the CampusOne sign-in window.

### Useful scripts

| Script | Purpose |
| :--- | :--- |
| `CampusOne.bat` | One-click launcher: starts the database, builds if needed, and opens the GUI. |
| `run.bat` | Same as above, but keeps the console visible for logs. |
| `build.bat` | Compiles `src/main/java` against `lib/*` and copies resources into `target/classes`. |
| `start-db.bat` | Starts (and initializes on first use) the project-local PostgreSQL cluster on port `5433`. |
| `stop-db.bat` | Cleanly stops the project-local PostgreSQL cluster. |

### Manual run

```powershell
.\start-db.bat
.\build.bat
java -cp "target\classes;lib\*" edu.campusone.Main
```

Stop the local database when you are done:

```powershell
.\stop-db.bat
```

### Database configuration

Out of the box, CampusOne connects to the project-local cluster on port `5433` with the local-only defaults built into `AppConfig`:

```properties
db.url=jdbc:postgresql://localhost:5433/campusone
db.user=campusone
db.password=campusone
```

These credentials only apply to the loopback-only `.localdb/` cluster created by `start-db.ps1`. To use an **external PostgreSQL server**, either set environment variables:

```powershell
$env:CAMPUSONE_DB_URL="jdbc:postgresql://localhost:5432/campusone"
$env:CAMPUSONE_DB_USER="campusone"
$env:CAMPUSONE_DB_PASSWORD="your-password"
```

…or create a local `db.properties` in the project root (it is git-ignored):

```properties
db.url=jdbc:postgresql://localhost:5432/campusone
db.user=campusone
db.password=your-password
```

Settings are resolved in this order: JVM system properties (`-Dcampusone.db.url=…`, `-Dcampusone.db.user=…`, `-Dcampusone.db.password=…`) → environment variables → `db.properties` → built-in defaults. Never commit real database passwords.

---

## Demo Credentials

The bundled sample database creates three demo accounts on first launch. The **Try a demo account** buttons on the login screen fill them in for you.

| Portal | Email | Password |
| :--- | :--- | :--- |
| **Administrator** | `admin@campusone.edu` | `Admin@123` |
| **Faculty** | `ayesha.khan@campusone.edu` | `Teacher@123` |
| **Student** | `hamza.ali@campusone.edu` | `Student@123` |

> [!NOTE]
> These accounts exist only in the seeded demo dataset. Students and faculty added from the Administrator portal receive the default passwords `Student@123` and `Teacher@123`; every user can change their password from **My Profile & Security**. Change or remove all demo accounts before using CampusOne with real data.

---

## License

Released under the [MIT License](LICENSE). © 2026 Adeel Tahir.
