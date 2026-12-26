-- Updates the ORIGINAL FinalProjectOOP database (2024) for the improved app.
-- Keeps every student, course and payment. Make a backup first (see README).
-- Old plain-text passwords keep working: each one is replaced by a hash the
-- first time that student signs in.

BEGIN;

ALTER TABLE applicants ALTER COLUMN studpass TYPE VARCHAR(255);
UPDATE applicants SET inpayment = 0 WHERE inpayment IS NULL;
UPDATE applicants SET finalpayment = 0 WHERE finalpayment IS NULL;
ALTER TABLE applicants ALTER COLUMN inpayment SET DEFAULT 0;
ALTER TABLE applicants ALTER COLUMN finalpayment SET DEFAULT 0;

CREATE TABLE IF NOT EXISTS admins (
    username      VARCHAR(50) PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL
);

-- The app now creates the password itself, so the trigger only makes the ID.
CREATE OR REPLACE FUNCTION before_insert_applicant() RETURNS trigger LANGUAGE plpgsql AS $$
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

-- Stop the same course being added twice to one student. Skipped, with a
-- notice, if the old data already contains duplicates.
DO $$
BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'applicant_courses_once') THEN
        RETURN;
    END IF;
    IF EXISTS (SELECT 1 FROM applicant_courses GROUP BY applicantid, courseid HAVING COUNT(*) > 1) THEN
        RAISE NOTICE 'Some students have the same course twice; duplicate rule not added.';
    ELSE
        ALTER TABLE applicant_courses ADD CONSTRAINT applicant_courses_once UNIQUE (applicantid, courseid);
    END IF;
END;
$$;

COMMIT;
