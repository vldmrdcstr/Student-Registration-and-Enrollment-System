# Frances University: Student Registration and Enrollment System

A desktop app for registering and enrolling students, made as a school project (Group 1, 2024).
It is written in Java with Swing (Eclipse WindowBuilder) and stores its data in PostgreSQL.

**Students** can apply, sign in, enroll again every semester, see their schedule, certificate of registration
and fees, pay in parts, see their payment history, edit their profile, ask to drop a course, and reset their
password by email.

**The administrator** can open and close enrollment, accept or reject applicants, manage courses and their slots,
choose courses for irregular students, approve drop requests, and record refunds.

## What you need

- Java 21 or newer
- PostgreSQL (made and tested with version 17)
- Eclipse with WindowBuilder, if you want to edit the screens visually

The libraries are already in `lib/`.

## Set up the database

Choose **one** of these.

### A. New, empty database

1. In pgAdmin, create a database named `FinalProjectOOP`.
2. Right-click it, choose **Query Tool**, then open and run `database/schema.sql`.
3. Open a new Query Tool window and run `database/courses.sql`.

### B. You already have a database from an older version

1. Close the app. Then **back up first:** in pgAdmin, right-click `FinalProjectOOP`, choose **Backup...**, and save the file.
2. Open the Query Tool and run the upgrade files **in this order**. Skip the first one if you already ran it.
   1. `database/upgrade_1_original.sql`: from the original 2024 version. Used to be named `upgrade_original.sql`.
   2. `database/upgrade_2_semesters.sql`: lets students enroll every semester.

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
4. Sign in as `admin` and open **Enrollment Settings** to set the school year, semester and dates.

If Windows complains that a path is too long, move the project to a shorter folder such as `C:\Projects\SERS`.

## The enrollment rules

- Students can only enroll in the semester that is open, between the opening and closing dates.
- One person cannot apply twice. A rejected applicant sees the reason and can apply again.
- Each course has a limited number of slots. A full or closed course takes nobody else.
- Irregular students cannot get two courses at the same time, the same course twice, or too many units.
- Returning students must pay their old balance first. After a 2nd semester they move up one year level.
- A course can be dropped until the last day to drop, but not the only course left.
- Fees are kept as they were when the student enrolled, even if the course price changes later.
- Students can pay in parts, but never more than they owe. Overpaid and rejected students appear under **Refunds**.
- Saving a course warns if its room, instructor or class already has something at that time.

## How the code is organised

Each layer only uses the ones below it.

| Folder in `src/sers/` | What it does |
| --- | --- |
| `ui` | The screens. They show things and pass on clicks. No rules, no SQL. |
| `ui/parts` | Small windows and helpers the screens share |
| `service` | The rules: who may enroll, drop or pay. No windows, no SQL. |
| `data` | The only place with SQL |
| `model` | Plain objects such as `Student`, `Course` and `Enrollment` |
| `util` | Settings file, form checks and names |

`src/images` has the pictures, `database` the SQL files, and `test` the automatic tests.

## Running the tests

In Eclipse, right-click the `test` folder and choose **Run As > JUnit Test**.

The enrollment rule tests **delete all students**, so they are skipped unless the database name ends in `_test`:

1. Create a database named `FinalProjectOOP_test`, then run `database/schema.sql` and `database/courses.sql` in it.
2. Copy `config.properties` to `config.test.properties` and change `db.url` so it ends in `FinalProjectOOP_test`.
3. In **Run Configurations > Arguments > VM arguments**, add `-Dsers.config=config.test.properties`.

## Known limits

- There are no grades yet, so the app cannot check prerequisites or whether a student passed.
- There is no waiting list, leave of absence or full withdrawal.
- An irregular student's courses cannot be added to after **Finish** is clicked.
- The windows have a fixed size and do not resize.
- Payments are only recorded; no real money is processed.
- The app connects straight to the database, so anyone who has `config.properties` can read all the data.
  That is fine for a school project, but not for a real school.
