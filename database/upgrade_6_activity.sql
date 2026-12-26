-- Adds the activity log: who changed what, and when.
-- Run upgrade_5_teachers.sql first, and make a backup (see README).
-- Only adds things: no student, course, grade or payment is changed. Running it twice is harmless.
-- The log starts empty, because nobody wrote down what happened before.

DO $$
BEGIN
    IF to_regclass('teachers') IS NULL THEN
        RAISE EXCEPTION 'Please run upgrade_5_teachers.sql first.';
    END IF;
    IF to_regclass('activity') IS NOT NULL THEN
        RAISE NOTICE 'This database is already upgraded. Nothing to do.';
        RETURN;
    END IF;

    CREATE TABLE activity (
        activityid BIGSERIAL PRIMARY KEY,
        happened   TIMESTAMP   NOT NULL DEFAULT CURRENT_TIMESTAMP,
        role       VARCHAR(20) NOT NULL CHECK (role IN ('Administrator', 'Teacher', 'Student')),
        who        TEXT NOT NULL,
        account    TEXT NOT NULL,
        kind       VARCHAR(20) NOT NULL,
        action     TEXT NOT NULL,
        about      TEXT NOT NULL,
        code       TEXT NOT NULL,
        details    TEXT NOT NULL
    );

    -- Entries can be added, but not changed or deleted, so nobody can quietly rewrite what happened.
    CREATE FUNCTION keep_activity() RETURNS trigger LANGUAGE plpgsql AS $f$
    BEGIN
        RAISE EXCEPTION 'The activity log cannot be changed or deleted.';
    END;
    $f$;
    CREATE TRIGGER keep_activity BEFORE UPDATE OR DELETE ON activity
        FOR EACH STATEMENT EXECUTE FUNCTION keep_activity();
END;
$$;
