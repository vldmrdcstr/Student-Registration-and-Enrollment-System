# Frances University: Student Registration and Enrollment System

A desktop app for registering and enrolling students, made as a school project (Group 1, 2024).
It is written in Java with Swing and stores its data in PostgreSQL.

**Students** can apply, sign in, enroll again every semester, see their schedule, grades, certificate of registration
and fees, pay in parts, see their payment history, edit their profile, ask to drop a course, and reset their
password by email.

**The administrator** can open and close enrollment, accept or reject applicants, manage courses, their slots and
prerequisites, enter grades, choose courses for irregular students, approve drop requests, and record refunds.

## What you need

- Java 21 or newer
- PostgreSQL (made and tested with version 17)
- Eclipse. The student screens were drawn with its WindowBuilder; the others are written by hand (see below).

The libraries are already in `lib/`.

## Set up the database

Choose **one** of these.

### A. New, empty database

1. In pgAdmin, create a database named `FinalProjectOOP`.
2. Right-click it, choose **Query Tool**, then open and run `database/schema.sql`.
3. Open a new Query Tool window and run `database/courses.sql`.

### B. You already have a database from an older version

1. Close the app. Then **back up first:** in pgAdmin, right-click `FinalProjectOOP`, choose **Backup...**, and save the file.
2. Open the Query Tool and run the upgrade files **in this order**. Skip the ones you already ran.
   1. `database/upgrade_1_original.sql`: from the original 2024 version. Used to be named `upgrade_original.sql`.
   2. `database/upgrade_2_semesters.sql`: lets students enroll every semester.
   3. `database/upgrade_3_grades.sql`: adds grades and prerequisites.
   4. `database/upgrade_4_split_courses.sql`: gives each semester its own courses. The original list had every course in
      both semesters. Skip it if you already changed the course list yourself.

The upgrades keep your students, courses and payments. Old student passwords still work, and each one is
replaced by a secure hash the first time that student signs in. After an upgrade, use only the newest version of
the app: older versions cannot read the upgraded database.

## Add your settings

Copy `config.example.properties` to `config.properties` and fill in your database password.
Email is optional; the file explains the options. Git ignores `config.properties`, so never put passwords
anywhere else in the project.

## Run it

1. In Eclipse: **File > Import > General > Existing Projects into Workspace**, then choose this folder.
2. Open `src/sers/App.java`, right-click, and choose **Run As > Java Application**.
3. The first time, the app asks you to choose the administrator password. The username is `admin`.
4. Sign in as `admin` and open **Settings** to set the school year, semester and dates.

The sign-in and administrator windows open full screen and fit any size from about 1024 x 700. In a small window the
menu on the left only shows icons. Click a column's name to sort by it. **Ctrl+F** goes to the search box and **F5**
reads the page again.

If Windows complains that a path is too long, move the project to a shorter folder such as `C:\Projects\SERS`.

## The enrollment rules

- Students can only enroll in the semester that is open, between the opening and closing dates.
- One person cannot apply twice. A rejected applicant sees the reason and can apply again.
- After accepting or rejecting somebody, the administrator can still press **Undo**, unless the student already has
  chosen courses, grades or a dropped course. The student gets an email about the decision and another one about the undo.
- Each course has a limited number of slots. A full or closed course takes nobody else.
- Irregular students cannot get two courses at the same time, the same course twice, or too many units.
- Returning students must pay their old balance first, and all their grades must be in.
- A course can be dropped until the last day to drop, but not the only course left, or one that already has a grade.
- Fees are kept as they were when the student enrolled, even if the course price changes later.
- Students can pay in parts, but never more than they owe. Overpaid and rejected students appear under **Refunds**.
- Saving a course warns if its room, instructor or class already has something at that time.

### Grades and prerequisites

- The administrator enters grades under **Grades**, one class at a time. The scale is 1.00 (highest) to 3.00
  (lowest pass) in steps of 0.25, 5.00 (failed) and INC (incomplete). To use another scale, change
  `src/sers/model/Grades.java` and the grade check in the database.
- The general weighted average counts every grade with a number, weighted by units. A failed try still counts after
  the course is passed.
- Prerequisites are set under **Courses > Prerequisites**. There are none at first. A prerequisite must be offered in
  an earlier semester of the program than the course that needs it.
- Students who start in a higher year are not asked for courses from the years before.
- A passed course is not given again. A failed or dropped one can be taken again.
- Most courses are offered in only one semester, so a failed one usually has to wait until the next school year.
- Students who failed, dropped or have not taken something from earlier, or miss a prerequisite, enroll as **Irregular**.
  Once they have caught up, they can join a regular block again.
- Students move up one year after a 2nd semester, or earlier if they passed everything in their year.
  4th year students can keep enrolling until they have passed everything.

## How the code is organised

Each layer only uses the ones below it.

| Folder in `src/sers/` | What it does |
| --- | --- |
| `ui` | The screens. They show things and pass on clicks. No rules, no SQL. |
| `ui/admin` | The administrator's window, with one class for each page |
| `ui/look` | Colours, fonts, buttons, lists and layouts for the sign-in and administrator screens |
| `ui/parts` | Small windows and helpers the student screens use |
| `service` | The rules: who may enroll, drop or pay. No windows, no SQL. |
| `data` | The only place with SQL |
| `model` | Plain objects such as `Student`, `Course` and `Enrollment` |
| `util` | Settings file, form checks and names |

`src/images` has the pictures, `database` the SQL files, and `test` the automatic tests.

`LoginPage` and everything in `ui/admin` and `ui/look` are written by hand, because WindowBuilder places things at
fixed positions and these screens have to stretch. To change a colour or a font everywhere, edit
`src/sers/ui/look/Theme.java`. `StudentPage` and `RegistrationPage` can still be opened in WindowBuilder.

## Running the tests

In Eclipse, right-click the `test` folder and choose **Run As > JUnit Test**.

The enrollment rule tests **delete all students**, so they are skipped unless the database name ends in `_test`:

1. Create a database named `FinalProjectOOP_test`, then run `database/schema.sql` and `database/courses.sql` in it.
2. Copy `config.properties` to `config.test.properties` and change `db.url` so it ends in `FinalProjectOOP_test`.
3. In **Run Configurations > Arguments > VM arguments**, add `-Dsers.config=config.test.properties`.

## Known limits

- Changing a grade later does not undo an enrollment that was already approved.
- Only the administrator can enter grades; there are no teacher accounts.
- There is no waiting list, leave of absence or full withdrawal.
- An irregular student's courses cannot be added to after **Finish and enroll** is pressed.
- The student and application form windows still have the old look and a fixed size.
- Payments are only recorded; no real money is processed.
- The app connects straight to the database, so anyone who has `config.properties` can read all the data.
  That is fine for a school project, but not for a real school.
