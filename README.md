# Frances University: Student Registration and Enrollment System

A desktop app for registering and enrolling students, made as a school project (Group 1, 2024).
It is written in Java with Swing (Eclipse WindowBuilder) and stores its data in PostgreSQL.

**Students** can apply, review their details, pay an initial payment, sign in, see their schedule,
certificate of registration and fees, edit their profile, ask to drop a course, and reset their password by email.

**The administrator** can accept or reject applicants, manage courses, enroll irregular students,
view enrolled students, and approve drop requests.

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

### B. You already have the original 2024 database

1. **Back it up first:** in pgAdmin, right-click `FinalProjectOOP`, choose **Backup...**, and save the file.
2. Open the Query Tool and run `database/upgrade_original.sql`.

The upgrade keeps your students, courses and payments. Old student passwords still work, and each one is
replaced by a secure hash the first time that student signs in. After the upgrade, use only this version of
the app: the 2024 version cannot read the new passwords.

## Add your settings

Copy `config.example.properties` to `config.properties` and fill in your database password.
Email is optional; the file explains the options. Git ignores `config.properties`, so never put passwords
anywhere else in the project.

## Run it

1. In Eclipse: **File > Import > General > Existing Projects into Workspace**, then choose this folder.
2. Open `src/LoginPage.java`, right-click, and choose **Run As > Java Application**.
3. The first time, the app asks you to choose the administrator password. The username is `admin`.

If Windows complains that a path is too long, move the project to a shorter folder such as `C:\Projects\SERS`.

## How the code is organised

| Files in `src/` | What they do |
| --- | --- |
| `LoginPage`, `StudentRegistration`, `Student`, `Admin` | The screens |
| `Database` | The only place that opens database connections |
| `AppConfig` | Reads `config.properties` |
| `Passwords`, `PasswordDialog`, `AdminAccounts` | Password hashing, the new-password window, the admin login |
| `Mailer` | Sends email |
| `Fees`, `Checks`, `Names`, `Tables`, `ApplicantSummary` | Fee calculations, form checks, and small helpers |
| `images/` | Logo, backgrounds and icons |

## Known limits

- The academic year (2024-2025) is written directly in the screens.
- The windows have a fixed size and do not resize.
- Payments are only recorded; no real money is processed.
- The app connects straight to the database, so anyone who has `config.properties` can read all the data.
  That is fine for a school project, but not for a real school.
