-- Adds accounts for teachers, who can enter the grades of their own classes.
-- Run upgrade_3_grades.sql first, and make a backup (see README).
-- Only adds things: no student, course, grade or payment is changed. Running it twice is harmless.

DO $$
BEGIN
    IF to_regclass('prerequisites') IS NULL THEN
        RAISE EXCEPTION 'Please run upgrade_3_grades.sql first.';
    END IF;
    IF to_regclass('teachers') IS NOT NULL THEN
        RAISE NOTICE 'This database is already upgraded. Nothing to do.';
        RETURN;
    END IF;

    CREATE TABLE teachers (
        teacherid     SERIAL PRIMARY KEY,
        username      VARCHAR(30)  NOT NULL UNIQUE CHECK (username = LOWER(username)),
        name          VARCHAR(100) NOT NULL,
        password_hash VARCHAR(255) NOT NULL,
        newpassword   BOOLEAN NOT NULL DEFAULT TRUE,
        active        BOOLEAN NOT NULL DEFAULT TRUE
    );

    -- Who teaches the course. While it is empty, the app shows the name in "instructor", as before.
    ALTER TABLE courses ADD COLUMN teacherid INTEGER REFERENCES teachers (teacherid);

    -- The teacher who gave the grade. Empty if the administrator did.
    ALTER TABLE applicant_courses ADD COLUMN gradedby INTEGER REFERENCES teachers (teacherid);
END;
$$;
