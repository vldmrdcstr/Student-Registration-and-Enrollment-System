-- Adds grades, and which courses must be passed before others.
-- Run upgrade_2_semesters.sql first, and make a backup (see README).
-- Only adds things: no student, course or payment is changed. Running it twice is harmless.

DO $$
BEGIN
    IF to_regclass('enrollments') IS NULL THEN
        RAISE EXCEPTION 'Please run upgrade_2_semesters.sql first.';
    END IF;
    IF to_regclass('prerequisites') IS NOT NULL THEN
        RAISE NOTICE 'This database is already upgraded. Nothing to do.';
        RETURN;
    END IF;

    ALTER TABLE applicant_courses ADD COLUMN grade VARCHAR(4) CHECK (grade IN
        ('1.00', '1.25', '1.50', '1.75', '2.00', '2.25', '2.50', '2.75', '3.00', '5.00', 'INC'));

    CREATE TABLE prerequisites (
        program    VARCHAR(255) NOT NULL REFERENCES programs (program),
        coursecode VARCHAR(100) NOT NULL,
        needs      VARCHAR(100) NOT NULL,
        PRIMARY KEY (program, coursecode, needs),
        CHECK (coursecode <> needs)
    );
END;
$$;
