# Frances University: Student Registration and Enrollment System

A desktop app for registering and enrolling students, made as a school project (Group 1, 2024).
It is written in Java with Swing and stores its data in PostgreSQL.

**Students** can apply, sign in, enroll again every semester, see their timetable, grades, certificate of registration
and fees, pay in parts, see their payment history, edit their profile, ask to drop a course, and reset their
password by email. The timetable and the certificate can be printed.

**Teachers** can see their timetable and their students, and enter the grades of their own classes.

**The administrator** can open and close enrollment, accept or reject applicants, manage courses, their slots and
prerequisites, give teachers accounts and courses, enter grades, choose courses for irregular students, approve drop requests,
record refunds, and see who changed what.

## What you need

- Java 21 or newer
- PostgreSQL (made and tested with version 17)
- Eclipse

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
   5. `database/upgrade_5_teachers.sql`: adds teacher accounts.
   6. `database/upgrade_6_activity.sql`: adds the activity log, which starts empty.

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
5. Open **Teachers** to give your teachers accounts, if you want them to enter their own grades.

Every window opens full screen and fits any size from about 1024 x 700. In a small window the menu on the left only
shows icons. **F5** reads the page again. On the lists, click a column's name to sort by it, and press
**Ctrl+F** to search.

### Make the double-click app

You can also use the app without Eclipse, like any other Windows program:

1. Double-click `build-app.bat`. It needs the Java Development Kit (JDK) 21 or newer, and downloads nothing.
2. It makes a folder named `Frances University` in your user folder (`C:\Users\<you>`), and offers a shortcut on your Desktop.
3. Open `Frances University.exe` in that folder. Java is already inside, but PostgreSQL still has to run on the computer.

- **Build it again after every change to the code or upgrade of the database.** The app does not update itself. Close it first.
- It has its own `config.properties`, copied the first time. If you change your database password, change it there too.
- It writes error messages to `errors.log` in the same folder, because it has no console like Eclipse.
- **Do not share the folder as it is:** `config.properties` has your database password. Delete that file and `errors.log` first.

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

- Grades are entered under **Grades**, one class at a time. The scale is 1.00 (highest) to 3.00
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

### Teachers

- The administrator adds teachers under **Teachers**. The password is shown once, and teachers have to choose their own
  one the first time they sign in. If they forget it, the administrator gives them a new one.
- Every course has one instructor. Until it is given to an account, it keeps showing the name that was typed before.
  When a new account has the same name, the app offers to give it those courses.
- Teachers only see and grade the classes of their own courses. The administrator can see and correct every grade.
- When a course gets another teacher, classes that already have all their grades stay with the teacher who gave them.
  The other classes go to the new teacher.
- If two people have the same class open, neither can overwrite a grade the other just changed without seeing it first.
- A closed account cannot sign in. Its courses and grades stay as they are, and it can be opened again.

### Reports

- **Class list (Excel):** open a class under **Grades** and press **Save as Excel**. Teachers can do this for their own
  classes. It has the saved grades, so save new ones first.
- **Enrolled students (Excel):** under **Enrolled students**, press **Save as Excel**. The file gets what the list shows at
  that moment, so the search and the filters choose who is in it.
- **Grade slip (printed):** under **Enrolled students**, select a student and press **Print grade slip**. Students can print
  their own under **Courses and grades > My grades**. It needs at least one grade.
- The Excel files have names, emails, phone numbers and grades in them, and no password. Be careful who gets them.
- What goes into the Excel files is in `src/sers/service/Reports.java`.

### The activity log

- **Activity** shows the administrator who changed what, and when: grades, applications, drop requests, payments,
  refunds, courses, teacher accounts, student profiles and settings. Changes show the value before and after.
- An entry is saved together with the change itself, so there is never one without the other.
- Entries can be read but not edited or deleted, not even in pgAdmin with a normal `UPDATE` or `DELETE`.
- Passwords are never written down, only that somebody got a new one. Signing in is not recorded.
- For irregular students, the log has the courses they ended up with after **Finish and enroll**, not every click before it.
- In the code, a rule that changes something calls `ActivityLog.add` in the same transaction. New rules should do that too.

## How the code is organised

Each layer only uses the ones below it.

| Folder in `src/sers/` | What it does |
| --- | --- |
| `ui` | The screens. They show things and pass on clicks. No rules, no SQL. |
| `ui/admin` | The administrator's window, with one class for each page |
| `ui/teacher` | The teacher's window, with one class for each page |
| `ui/student` | The student's window, with one class for each page |
| `ui/apply` | The application form, with one class for each step |
| `ui/look` | Colours, fonts, buttons, form fields, lists and layouts |
| `ui/parts` | What several windows share: the window with a menu, lists, the grades page, the timetable, printing and saving files |
| `service` | The rules: who may enroll, drop or pay. No windows, no SQL. |
| `data` | The only place with SQL |
| `model` | Plain objects such as `Student`, `Course` and `Enrollment` |
| `util` | Settings file, form checks, names and Excel files |

`src/images` has the pictures, `database` the SQL files, `test` the automatic tests, and `tools` the icon of the
double-click app that `build-app.bat` makes.

All screens are written by hand, because WindowBuilder places things at fixed positions and these screens have to
stretch. To change a colour or a font everywhere, edit `src/sers/ui/look/Theme.java`.

## Running the tests

In Eclipse, right-click the `test` folder and choose **Run As > JUnit Test**.

The enrollment rule tests **delete all students**, so they are skipped unless the database name ends in `_test`:

1. Create a database named `FinalProjectOOP_test`, then run `database/schema.sql` and `database/courses.sql` in it.
2. Copy `config.properties` to `config.test.properties` and change `db.url` so it ends in `FinalProjectOOP_test`.
3. In **Run Configurations > Arguments > VM arguments**, add `-Dsers.config=config.test.properties`.

## Known limits

- Changing a grade later does not undo an enrollment that was already approved.
- Teacher accounts have no email address, so teachers cannot reset their password themselves.
- The activity log starts when it was added. It does not know about changes made directly in the database.
- There is only one administrator account, so the log cannot tell apart two people who share it.
- There is no waiting list, leave of absence or full withdrawal.
- An irregular student's courses cannot be added to after **Finish and enroll** is pressed.
- Payments are only recorded; no real money is processed.
- The app connects straight to the database, so anyone who has `config.properties` can read all the data.
  That is fine for a school project, but not for a real school.

## License

You may use, change and share this code, also in your own projects, as long as you keep the notice in
[LICENSE](LICENSE) (MIT License). To make your own version, fork the repository or download it.

These have their own licenses:

- `src/images/login-bg.jpg`: photo by Keming Tan,
  [from Unsplash](https://unsplash.com/photos/a-person-standing-in-front-of-a-large-brick-building-xMygEKgsnes)
- `src/images/campus-bg.jpg`: [from Pixabay](https://pixabay.com/photos/university-china-kunming-6699377/)
- The libraries in `lib/`: PostgreSQL JDBC Driver, Jakarta Mail and Jakarta Activation
