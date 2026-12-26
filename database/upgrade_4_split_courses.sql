-- Gives each semester its own courses. The original list had every course in both semesters.
-- Run upgrade_3_grades.sql first, and make a backup (see README).
-- Nothing is deleted: each course is closed in one of its two semesters, so students who already have it keep it.
-- To undo it for a course, tick "Offered to students" again under Courses. Running this twice is harmless.

WITH split (code, semester) AS (VALUES
    -- 1st year: programming comes first, then the courses that build on it
    ('101', '1st Semester'), ('106', '1st Semester'), ('107', '1st Semester'), ('PE101', '1st Semester'),
    ('102', '2nd Semester'), ('103', '2nd Semester'), ('104', '2nd Semester'), ('105', '2nd Semester'),
    -- 2nd year
    ('108', '1st Semester'), ('111', '1st Semester'),
    ('109', '2nd Semester'), ('110', '2nd Semester'), ('ETHICS101', '2nd Semester'),
    -- 3rd year
    ('112', '1st Semester'), ('114', '1st Semester'), ('STS101', '1st Semester'),
    ('113', '2nd Semester'), ('115', '2nd Semester'),
    -- 4th year
    ('116', '1st Semester'), ('118', '1st Semester'), ('MATH101', '1st Semester'),
    ('117', '2nd Semester'), ('119', '2nd Semester')
)
UPDATE courses c SET enrollmentstatus = 'Closed'
FROM split s
WHERE c.coursecode IN (s.code, 'BSIT' || s.code, 'BSCS' || s.code, 'BSCpE' || s.code)
  AND c.semester <> s.semester
  AND c.enrollmentstatus = 'Offered'
  AND EXISTS (SELECT 1 FROM courses twin WHERE twin.program = c.program AND twin.yearlvl = c.yearlvl
              AND twin.coursecode = c.coursecode AND twin.semester = s.semester AND twin.enrollmentstatus = 'Offered');
