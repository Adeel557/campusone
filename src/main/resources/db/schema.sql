-- CampusOne University Management System - PostgreSQL schema
-- Safe to run on every startup: all objects use IF NOT EXISTS.

CREATE TABLE IF NOT EXISTS departments (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code        VARCHAR(10)  NOT NULL UNIQUE,
    name        VARCHAR(100) NOT NULL,
    building    VARCHAR(60),
    hod         VARCHAR(100)
);

CREATE TABLE IF NOT EXISTS users (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    email         VARCHAR(120) NOT NULL UNIQUE,
    password_hash TEXT         NOT NULL,
    role          VARCHAR(20)  NOT NULL CHECK (role IN ('ADMIN', 'TEACHER', 'STUDENT')),
    full_name     VARCHAR(120) NOT NULL,
    active        BOOLEAN      NOT NULL DEFAULT TRUE,
    last_login_at TIMESTAMP,
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS students (
    id             INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id        INTEGER UNIQUE REFERENCES users(id) ON DELETE SET NULL,
    roll_no        VARCHAR(30)  NOT NULL UNIQUE,
    first_name     VARCHAR(60)  NOT NULL,
    last_name      VARCHAR(60)  NOT NULL,
    email          VARCHAR(120) NOT NULL UNIQUE,
    phone          VARCHAR(25),
    gender         VARCHAR(15),
    date_of_birth  DATE,
    department_id  INTEGER REFERENCES departments(id) ON DELETE SET NULL,
    program        VARCHAR(80),
    semester       INTEGER      NOT NULL DEFAULT 1 CHECK (semester BETWEEN 1 AND 12),
    batch          VARCHAR(20),
    cgpa           NUMERIC(3,2) NOT NULL DEFAULT 0.00 CHECK (cgpa BETWEEN 0 AND 4),
    status         VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                   CHECK (status IN ('ACTIVE', 'SUSPENDED', 'GRADUATED', 'INACTIVE')),
    address        TEXT,
    admission_date DATE         NOT NULL DEFAULT CURRENT_DATE,
    created_at     TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS teachers (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    user_id       INTEGER UNIQUE REFERENCES users(id) ON DELETE SET NULL,
    employee_no   VARCHAR(30)  NOT NULL UNIQUE,
    first_name    VARCHAR(60)  NOT NULL,
    last_name     VARCHAR(60)  NOT NULL,
    email         VARCHAR(120) NOT NULL UNIQUE,
    phone         VARCHAR(25),
    department_id INTEGER REFERENCES departments(id) ON DELETE SET NULL,
    designation   VARCHAR(80),
    qualification VARCHAR(120),
    office        VARCHAR(40),
    joining_date  DATE         NOT NULL DEFAULT CURRENT_DATE,
    status        VARCHAR(20)  NOT NULL DEFAULT 'ACTIVE'
                  CHECK (status IN ('ACTIVE', 'ON_LEAVE', 'INACTIVE')),
    created_at    TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS courses (
    id           INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    code         VARCHAR(15)  NOT NULL UNIQUE,
    title        VARCHAR(120) NOT NULL,
    description  TEXT,
    department_id INTEGER REFERENCES departments(id) ON DELETE SET NULL,
    credit_hours INTEGER      NOT NULL CHECK (credit_hours BETWEEN 1 AND 6),
    capacity     INTEGER      NOT NULL CHECK (capacity BETWEEN 1 AND 500),
    teacher_id   INTEGER REFERENCES teachers(id) ON DELETE SET NULL,
    schedule_day VARCHAR(12),
    start_time   TIME,
    end_time     TIME,
    room         VARCHAR(30),
    status       VARCHAR(20)  NOT NULL DEFAULT 'OPEN'
                 CHECK (status IN ('OPEN', 'CLOSED', 'ARCHIVED')),
    created_at   TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS enrollments (
    id          INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id  INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    course_id   INTEGER NOT NULL REFERENCES courses(id) ON DELETE CASCADE,
    enrolled_at DATE    NOT NULL DEFAULT CURRENT_DATE,
    marks       NUMERIC(5,2) CHECK (marks BETWEEN 0 AND 100),
    grade       VARCHAR(2),
    status      VARCHAR(20) NOT NULL DEFAULT 'ENROLLED'
                CHECK (status IN ('ENROLLED', 'COMPLETED', 'DROPPED')),
    UNIQUE (student_id, course_id)
);

CREATE TABLE IF NOT EXISTS attendance (
    id            INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    enrollment_id INTEGER NOT NULL REFERENCES enrollments(id) ON DELETE CASCADE,
    date          DATE    NOT NULL,
    status        VARCHAR(10) NOT NULL
                  CHECK (status IN ('PRESENT', 'ABSENT', 'LATE', 'EXCUSED')),
    remarks       VARCHAR(200),
    recorded_by   INTEGER REFERENCES users(id) ON DELETE SET NULL,
    updated_at    TIMESTAMP NOT NULL DEFAULT NOW(),
    UNIQUE (enrollment_id, date)
);

CREATE TABLE IF NOT EXISTS announcements (
    id         INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    title      VARCHAR(160) NOT NULL,
    body       TEXT         NOT NULL,
    audience   VARCHAR(12)  NOT NULL DEFAULT 'ALL'
               CHECK (audience IN ('ALL', 'STUDENTS', 'TEACHERS', 'ADMINS')),
    priority   VARCHAR(12)  NOT NULL DEFAULT 'NORMAL'
               CHECK (priority IN ('NORMAL', 'IMPORTANT', 'URGENT')),
    pinned     BOOLEAN      NOT NULL DEFAULT FALSE,
    posted_by  INTEGER REFERENCES users(id) ON DELETE SET NULL,
    created_at TIMESTAMP    NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS fees (
    id             INTEGER GENERATED ALWAYS AS IDENTITY PRIMARY KEY,
    student_id     INTEGER NOT NULL REFERENCES students(id) ON DELETE CASCADE,
    title          VARCHAR(120)  NOT NULL,
    amount         NUMERIC(10,2) NOT NULL CHECK (amount > 0),
    paid_amount    NUMERIC(10,2) NOT NULL DEFAULT 0 CHECK (paid_amount >= 0),
    due_date       DATE          NOT NULL,
    status         VARCHAR(12)   NOT NULL DEFAULT 'PENDING'
                   CHECK (status IN ('PENDING', 'PAID', 'OVERDUE')),
    paid_at        TIMESTAMP,
    payment_method VARCHAR(40),
    created_at     TIMESTAMP     NOT NULL DEFAULT NOW()
);

CREATE INDEX IF NOT EXISTS idx_students_department ON students(department_id);
CREATE INDEX IF NOT EXISTS idx_students_status ON students(status);
CREATE INDEX IF NOT EXISTS idx_teachers_department ON teachers(department_id);
CREATE INDEX IF NOT EXISTS idx_courses_teacher ON courses(teacher_id);
CREATE INDEX IF NOT EXISTS idx_courses_department ON courses(department_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_student ON enrollments(student_id);
CREATE INDEX IF NOT EXISTS idx_enrollments_course ON enrollments(course_id);
CREATE INDEX IF NOT EXISTS idx_attendance_enrollment_date ON attendance(enrollment_id, date);
CREATE INDEX IF NOT EXISTS idx_announcements_created ON announcements(created_at DESC);
CREATE INDEX IF NOT EXISTS idx_fees_student ON fees(student_id);
CREATE INDEX IF NOT EXISTS idx_fees_status ON fees(status);
