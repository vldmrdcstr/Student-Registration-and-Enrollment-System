-- Frances University SERS: complete database structure for a NEW, empty database.
-- Already have the original FinalProjectOOP database? Run upgrade_original.sql instead.
-- Afterwards run courses.sql to add the programs and the course list.

BEGIN;

CREATE TABLE programs (
    program VARCHAR(255) PRIMARY KEY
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
    time             VARCHAR(100),
    room             VARCHAR(100),
    fees             INTEGER,        -- 250 per unit
    enrollmentstatus VARCHAR(100) DEFAULT 'Offered'
);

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
    type         VARCHAR(50),        -- 'Regular' or 'Irregular'
    yearlvl      VARCHAR(100),       -- '1st Year (Freshman)' ...
    program      VARCHAR(255) REFERENCES programs (program),
    block        VARCHAR(50),
    semester     VARCHAR(100),
    inpayment    INTEGER DEFAULT 0,  -- paid while registering
    finalpayment INTEGER DEFAULT 0,  -- total paid afterwards
    studid       VARCHAR(20) UNIQUE, -- filled in by the trigger below
    studpass     VARCHAR(255),       -- salted hash, never the password itself
    regstatus    VARCHAR(20)         -- Pending, Course Pending, Enrolled, Rejected
);

CREATE TABLE applicant_courses (
    applicant_courseid SERIAL PRIMARY KEY,
    applicantid        INTEGER REFERENCES applicants (applicantid),
    courseid           INTEGER REFERENCES courses (courseid),
    coursestatus       VARCHAR(50) DEFAULT 'Active',  -- Active, Drop Request, Dropped
    dropreason         VARCHAR(255),
    CONSTRAINT applicant_courses_once UNIQUE (applicantid, courseid)
);

CREATE TABLE admins (
    username      VARCHAR(50) PRIMARY KEY,
    password_hash VARCHAR(255) NOT NULL
);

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

COMMIT;
