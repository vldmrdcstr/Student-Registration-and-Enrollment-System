-- Frances University SERS: complete database structure for a NEW, empty database.
-- Already have an older database? Run the upgrade files instead (see README).
-- Afterwards run courses.sql to add the programs and the course list.

BEGIN;

CREATE TABLE programs (
    program VARCHAR(255) PRIMARY KEY
);

-- One row: which semester students can enroll in now, and the rules for it.
CREATE TABLE settings (
    id         INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
    schoolyear VARCHAR(9)  NOT NULL,             -- '2024-2025'
    semester   VARCHAR(20) NOT NULL CHECK (semester IN ('1st Semester', '2nd Semester')),
    opens      DATE,                             -- empty = no limit
    closes     DATE,
    dropuntil  DATE,
    maxunits   INTEGER NOT NULL DEFAULT 25 CHECK (maxunits > 0)
);
INSERT INTO settings (schoolyear, semester) VALUES ('2024-2025', '1st Semester');

-- Teachers can sign in and enter the grades of their own classes.
CREATE TABLE teachers (
    teacherid     SERIAL PRIMARY KEY,
    username      VARCHAR(30)  NOT NULL UNIQUE CHECK (username = LOWER(username)),
    name          VARCHAR(100) NOT NULL,          -- what students see on their courses
    password_hash VARCHAR(255) NOT NULL,
    newpassword   BOOLEAN NOT NULL DEFAULT TRUE,  -- they must choose their own password first
    active        BOOLEAN NOT NULL DEFAULT TRUE   -- a closed account cannot sign in
);

CREATE TABLE courses (
    courseid         SERIAL PRIMARY KEY,
    program          VARCHAR(255) REFERENCES programs (program),
    coursecode       VARCHAR(100),
    coursename       VARCHAR(100),
    semester         VARCHAR(100),   -- '1st Semester' or '2nd Semester'
    yearlvl          VARCHAR(100),   -- '1st Year' ... '4th Year'
    instructor       VARCHAR(100),
    units            INTEGER,
    dow              VARCHAR(100),   -- day of the week
    time             VARCHAR(100),   -- '08:00 AM - 10:00 AM'
    room             VARCHAR(100),
    fees             INTEGER,        -- 250 per unit
    enrollmentstatus VARCHAR(100) DEFAULT 'Offered',  -- Offered or Closed
    slots            INTEGER NOT NULL DEFAULT 40 CHECK (slots > 0),
    teacherid        INTEGER REFERENCES teachers (teacherid)  -- while empty, the name in "instructor" is shown
);

-- The person. What they enroll in each semester is in enrollments.
CREATE TABLE applicants (
    applicantid  SERIAL PRIMARY KEY,
    fname        VARCHAR(100),
    mname        VARCHAR(100),
    lname        VARCHAR(100),
    dob          VARCHAR(20),        -- MM/dd/yyyy
    age          VARCHAR(5),
    gender       VARCHAR(10),
    nationality  VARCHAR(100),
    permadd      VARCHAR(255),
    curradd      VARCHAR(255),
    email        VARCHAR(255),
    phone        VARCHAR(50),
    father       VARCHAR(255),
    mother       VARCHAR(255),
    guardian     VARCHAR(255),
    relationship VARCHAR(100),
    parphone     VARCHAR(50),
    prevschool   VARCHAR(255),
    strand_prog  VARCHAR(255),
    schadd       VARCHAR(255),
    schemail     VARCHAR(255),
    schphone     VARCHAR(50),
    program      VARCHAR(255) REFERENCES programs (program),
    studid       VARCHAR(20) UNIQUE, -- filled in by the trigger below
    studpass     VARCHAR(255)        -- salted hash, never the password itself
);

-- One row per student per semester.
CREATE TABLE enrollments (
    enrollmentid SERIAL PRIMARY KEY,
    applicantid  INTEGER NOT NULL REFERENCES applicants (applicantid),
    schoolyear   VARCHAR(9)   NOT NULL,
    semester     VARCHAR(20)  NOT NULL,
    yearlvl      VARCHAR(100) NOT NULL,  -- '1st Year (Freshman)' ...
    type         VARCHAR(50)  NOT NULL,  -- Regular or Irregular
    block        VARCHAR(50),
    status       VARCHAR(20)  NOT NULL
                 CHECK (status IN ('Pending', 'Course Pending', 'Enrolled', 'Rejected')),
    note         VARCHAR(255),           -- why it was rejected
    requested    DATE DEFAULT CURRENT_DATE,
    CONSTRAINT enrollments_once_per_term UNIQUE (applicantid, schoolyear, semester)
);

CREATE TABLE applicant_courses (
    applicant_courseid SERIAL PRIMARY KEY,
    courseid           INTEGER NOT NULL REFERENCES courses (courseid),
    coursestatus       VARCHAR(50) DEFAULT 'Active',  -- Active, Drop Request, Dropped
    dropreason         VARCHAR(255),
    enrollmentid       INTEGER NOT NULL REFERENCES enrollments (enrollmentid),
    fee                INTEGER NOT NULL,  -- price when enrolled, so later price changes do not alter old bills
    grade              VARCHAR(4) CHECK (grade IN  -- empty until the grade is in
        ('1.00', '1.25', '1.50', '1.75', '2.00', '2.25', '2.50', '2.75', '3.00', '5.00', 'INC')),
    gradedby           INTEGER REFERENCES teachers (teacherid),  -- empty if the administrator gave the grade
    CONSTRAINT applicant_courses_once UNIQUE (enrollmentid, courseid)
);

-- "needs" must be passed before "coursecode" can be taken. Uses codes, not course IDs, because the
-- same course can be offered in both semesters.
CREATE TABLE prerequisites (
    program    VARCHAR(255) NOT NULL REFERENCES programs (program),
    coursecode VARCHAR(100) NOT NULL,
    needs      VARCHAR(100) NOT NULL,
    PRIMARY KEY (program, coursecode, needs),
    CHECK (coursecode <> needs)
);

-- Every payment. A refund is a negative amount.
CREATE TABLE payments (
    paymentid    SERIAL PRIMARY KEY,
    enrollmentid INTEGER NOT NULL REFERENCES enrollments (enrollmentid),
    amount       INTEGER NOT NULL CHECK (amount <> 0),
    method       VARCHAR(50) NOT NULL,
    paid_on      TIMESTAMP DEFAULT CURRENT_TIMESTAMP  -- empty for payments made before this was recorded
);

CREATE TABLE admins (
    username      VARCHAR(50) PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL
);

-- Who changed what, and when. The names are kept as they were that day.
CREATE TABLE activity (
    activityid BIGSERIAL PRIMARY KEY,
    happened   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
    role       VARCHAR(20) NOT NULL CHECK (role IN ('Administrator', 'Teacher', 'Student')),
    who        TEXT NOT NULL,         -- the person who did it
    account    TEXT NOT NULL,         -- their username or student ID
    kind       VARCHAR(20) NOT NULL,  -- "Grades", "Payments" and so on, see Activity.java
    action     TEXT NOT NULL,
    about      TEXT NOT NULL,         -- the student, course or teacher it was done to
    code       TEXT NOT NULL,         -- their student ID, course code or username
    details    TEXT NOT NULL          -- one "Label: value" on each line
);

CREATE INDEX applicant_courses_course ON applicant_courses (courseid);
CREATE INDEX payments_enrollment ON payments (enrollmentid);

-- Gives every new applicant a random, unused student ID such as 42-31877.
CREATE FUNCTION before_insert_applicant() RETURNS trigger LANGUAGE plpgsql AS $$
DECLARE
    new_id VARCHAR(8);
BEGIN
    LOOP
        new_id := CONCAT(FLOOR(RANDOM() * 90) + 10, '-', FLOOR(RANDOM() * 90000) + 10000);
        EXIT WHEN NOT EXISTS (SELECT 1 FROM applicants WHERE studid = new_id);
    END LOOP;
    NEW.studid := new_id;
    RETURN NEW;
END;
$$;

CREATE TRIGGER before_insert_applicant BEFORE INSERT ON applicants
    FOR EACH ROW EXECUTE FUNCTION before_insert_applicant();

-- Entries can be added, but not changed or deleted, so nobody can quietly rewrite what happened.
CREATE FUNCTION keep_activity() RETURNS trigger LANGUAGE plpgsql AS $$
BEGIN
    RAISE EXCEPTION 'The activity log cannot be changed or deleted.';
END;
$$;

CREATE TRIGGER keep_activity BEFORE UPDATE OR DELETE ON activity
    FOR EACH STATEMENT EXECUTE FUNCTION keep_activity();

COMMIT;
