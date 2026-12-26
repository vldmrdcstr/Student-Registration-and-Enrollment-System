-- Lets students enroll every semester instead of only once.
-- Run upgrade_1_original.sql first, and make a backup (see README).
-- Moves each student's semester details, courses and payments into the new tables.
-- If anything does not add up, nothing is changed. Running it twice is harmless.

DO $$
DECLARE
    paid_before    BIGINT;
    paid_after     BIGINT;
    courses_before BIGINT;
BEGIN
    IF to_regclass('admins') IS NULL THEN
        RAISE EXCEPTION 'Please run upgrade_1_original.sql first.';
    END IF;
    IF to_regclass('enrollments') IS NOT NULL THEN
        RAISE NOTICE 'This database is already upgraded. Nothing to do.';
        RETURN;
    END IF;

    SELECT COALESCE(SUM(COALESCE(inpayment, 0) + COALESCE(finalpayment, 0)), 0) INTO paid_before FROM applicants;
    SELECT COUNT(*) INTO courses_before FROM applicant_courses;

    CREATE TABLE settings (
        id         INTEGER PRIMARY KEY DEFAULT 1 CHECK (id = 1),
        schoolyear VARCHAR(9)  NOT NULL,
        semester   VARCHAR(20) NOT NULL CHECK (semester IN ('1st Semester', '2nd Semester')),
        opens      DATE,
        closes     DATE,
        dropuntil  DATE,
        maxunits   INTEGER NOT NULL DEFAULT 25 CHECK (maxunits > 0)
    );
    INSERT INTO settings (schoolyear, semester) VALUES ('2024-2025', '1st Semester');

    ALTER TABLE courses ADD COLUMN slots INTEGER NOT NULL DEFAULT 40 CHECK (slots > 0);

    CREATE TABLE enrollments (
        enrollmentid SERIAL PRIMARY KEY,
        applicantid  INTEGER NOT NULL REFERENCES applicants (applicantid),
        schoolyear   VARCHAR(9)   NOT NULL,
        semester     VARCHAR(20)  NOT NULL,
        yearlvl      VARCHAR(100) NOT NULL,
        type         VARCHAR(50)  NOT NULL,
        block        VARCHAR(50),
        status       VARCHAR(20)  NOT NULL
                     CHECK (status IN ('Pending', 'Course Pending', 'Enrolled', 'Rejected')),
        note         VARCHAR(255),
        requested    DATE DEFAULT CURRENT_DATE,
        CONSTRAINT enrollments_once_per_term UNIQUE (applicantid, schoolyear, semester)
    );
    -- The original app was used for school year 2024-2025 only.
    INSERT INTO enrollments (applicantid, schoolyear, semester, yearlvl, type, block, status, requested)
        SELECT applicantid, '2024-2025', semester, yearlvl, type, block, regstatus, NULL
        FROM applicants ORDER BY applicantid;

    ALTER TABLE applicant_courses ADD COLUMN enrollmentid INTEGER REFERENCES enrollments (enrollmentid);
    ALTER TABLE applicant_courses ADD COLUMN fee INTEGER;
    UPDATE applicant_courses ac SET enrollmentid = e.enrollmentid, fee = COALESCE(c.fees, 0)
        FROM enrollments e, courses c WHERE e.applicantid = ac.applicantid AND c.courseid = ac.courseid;
    ALTER TABLE applicant_courses ALTER COLUMN enrollmentid SET NOT NULL;
    ALTER TABLE applicant_courses ALTER COLUMN fee SET NOT NULL;
    ALTER TABLE applicant_courses ALTER COLUMN courseid SET NOT NULL;
    ALTER TABLE applicant_courses DROP COLUMN applicantid;  -- also drops the old duplicate rule
    -- If this line fails, a student has the same course twice: remove one of the two first.
    ALTER TABLE applicant_courses ADD CONSTRAINT applicant_courses_once UNIQUE (enrollmentid, courseid);

    CREATE TABLE payments (
        paymentid    SERIAL PRIMARY KEY,
        enrollmentid INTEGER NOT NULL REFERENCES enrollments (enrollmentid),
        amount       INTEGER NOT NULL CHECK (amount <> 0),
        method       VARCHAR(50) NOT NULL,
        paid_on      TIMESTAMP DEFAULT CURRENT_TIMESTAMP
    );
    INSERT INTO payments (enrollmentid, amount, method, paid_on)
        SELECT e.enrollmentid, a.inpayment, 'Initial payment', NULL
        FROM applicants a JOIN enrollments e USING (applicantid) WHERE a.inpayment <> 0 ORDER BY 1;
    INSERT INTO payments (enrollmentid, amount, method, paid_on)
        SELECT e.enrollmentid, a.finalpayment, 'Payment', NULL
        FROM applicants a JOIN enrollments e USING (applicantid) WHERE a.finalpayment <> 0 ORDER BY 1;

    ALTER TABLE applicants DROP COLUMN type, DROP COLUMN yearlvl, DROP COLUMN block, DROP COLUMN semester,
        DROP COLUMN regstatus, DROP COLUMN inpayment, DROP COLUMN finalpayment;

    -- Two students must never share a student ID.
    ALTER TABLE applicants ADD CONSTRAINT applicants_studid_key UNIQUE (studid);

    CREATE INDEX applicant_courses_course ON applicant_courses (courseid);
    CREATE INDEX payments_enrollment ON payments (enrollmentid);

    SELECT COALESCE(SUM(amount), 0) INTO paid_after FROM payments;
    IF paid_after <> paid_before
            OR (SELECT COUNT(*) FROM enrollments) <> (SELECT COUNT(*) FROM applicants)
            OR (SELECT COUNT(*) FROM applicant_courses) <> courses_before THEN
        RAISE EXCEPTION 'The totals do not match, so nothing was changed.';
    END IF;
END;
$$;
