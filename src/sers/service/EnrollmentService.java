package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.SettingsData;
import sers.data.StudentData;
import sers.model.AcademicRecord;
import sers.model.Activity;
import sers.model.Balance;
import sers.model.Course;
import sers.model.CourseChoice;
import sers.model.DropRequest;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.model.NextTerm;
import sers.model.Settings;
import sers.model.Student;
import sers.model.Term;
import sers.service.ActivityLog.By;
import sers.service.ActivityLog.Lines;
import sers.util.Names;

/** Everything that happens to an enrollment: approval, courses, dropping, and enrolling again next semester. */
public final class EnrollmentService {

	private EnrollmentService() {
	}

	// ---- Lists ----

	public static List<EnrollmentRow> list(String status, Filter filter) throws SQLException {
		return Database.read(con -> EnrollmentData.list(con, status, filter, PaymentService.MISCELLANEOUS));
	}

	/** All of a student's semesters, newest first. */
	public static List<Enrollment> ofStudent(int applicantID) throws SQLException {
		return Database.read(con -> EnrollmentData.ofStudent(con, applicantID));
	}

	public static List<EnrolledCourse> courses(int enrollmentID) throws SQLException {
		return Database.read(con -> EnrollmentData.courses(con, enrollmentID));
	}

	public static List<DropRequest> dropRequests() throws SQLException {
		return Database.read(EnrollmentData::dropRequests);
	}

	// ---- Approving and rejecting ----

	/** Regular students are enrolled at once. Irregular students wait for the administrator to pick their courses. */
	public static void accept(int enrollmentID) throws SQLException {
		Enrollment accepted = Database.inTransaction(con -> {
			Enrollment enrollment = lockWithStatus(con, enrollmentID, Enrollment.PENDING, "This application was already decided.");
			if (enrollment.isRegular()) {
				EnrollmentData.removeClosedCourses(con, enrollmentID);
				List<EnrolledCourse> courses = EnrollmentData.courses(con, enrollmentID);
				if (courses.isEmpty()) {
					throw new RuleException("None of this student's courses are offered any more.");
				}
				AcademicRecord record = GradeService.record(con, enrollment);
				for (EnrolledCourse taken : courses) {
					checkSeat(con, taken.course().id(), enrollment.term());
					String problem = record.problem(taken.course()); // a grade may have changed since
					if (problem != null) {
						throw new RuleException("This student cannot take " + taken.course().code() + " now: " + problem
								+ ". Please reject the application, so the student can enroll again as Irregular.");
					}
				}
			}
			EnrollmentData.setStatus(con, enrollmentID, enrollment.isRegular() ? Enrollment.ENROLLED : Enrollment.COURSE_PENDING, null);
			log(con, enrollment, "Accepted an application", ActivityLog.lines(enrollment));
			return enrollment;
		});
		Emails.accepted(Database.read(con -> StudentData.ofEnrollment(con, enrollmentID)), accepted);
	}

	/** The reason may be empty. The student sees it. */
	public static void reject(int enrollmentID, String reason) throws SQLException {
		String note = reason.isBlank() ? null : reason.trim();
		if (note != null && note.length() > 255) {
			throw new RuleException("Please keep the reason under 255 characters.");
		}
		Enrollment rejected = Database.inTransaction(con -> {
			Enrollment enrollment = lockWithStatus(con, enrollmentID, Enrollment.PENDING, "This application was already decided.");
			EnrollmentData.setStatus(con, enrollmentID, Enrollment.REJECTED, note);
			log(con, enrollment, "Rejected an application", ActivityLog.lines(enrollment).add("Reason", note));
			return enrollment;
		});
		Emails.rejected(Database.read(con -> StudentData.ofEnrollment(con, enrollmentID)), rejected, note);
	}

	/** Puts an application that was just accepted or rejected back on the waiting list, and tells the student. */
	public static void undoDecision(int enrollmentID) throws SQLException {
		Enrollment undone = Database.inTransaction(con -> {
			Enrollment enrollment = EnrollmentData.lock(con, enrollmentID);
			if (enrollment == null || enrollment.status().equals(Enrollment.PENDING)) {
				throw new RuleException("This application is already waiting for a decision.");
			}
			boolean chosen = enrollment.status().equals(Enrollment.COURSE_PENDING) && !EnrollmentData.courses(con, enrollmentID).isEmpty();
			if (chosen || EnrollmentData.hasProgress(con, enrollmentID) || !enrollment.isRegular() && enrollment.isEnrolled()) {
				throw new RuleException("This can no longer be undone, because the student's courses or grades changed since.");
			}
			EnrollmentData.setStatus(con, enrollmentID, Enrollment.PENDING, null);
			log(con, enrollment, enrollment.isRejected() ? "Took back a rejection" : "Took back an acceptance", ActivityLog.lines(enrollment));
			return enrollment;
		});
		Emails.decisionUndone(Database.read(con -> StudentData.ofEnrollment(con, enrollmentID)), undone);
	}

	/** Records what the administrator did with somebody's enrollment. */
	private static void log(Connection con, Enrollment enrollment, String action, Lines details) throws SQLException {
		ActivityLog.add(con, By.ADMIN, Activity.ENROLLMENT, action, StudentData.ofEnrollment(con, enrollment.id()), details);
	}

	private static Enrollment lockWithStatus(Connection con, int enrollmentID, String status, String otherwise) throws SQLException {
		Enrollment enrollment = EnrollmentData.lock(con, enrollmentID);
		if (enrollment == null || !enrollment.status().equals(status)) {
			throw new RuleException(otherwise);
		}
		return enrollment;
	}

	private static void checkSeat(Connection con, int courseID, Term term) throws SQLException {
		Course course = CourseData.lock(con, courseID);
		int taken = CourseData.seatsTaken(con, courseID, term.schoolYear());
		if (taken >= course.slots()) {
			throw new RuleException(course.code() + " " + course.name() + " is full (" + taken + " of " + course.slots()
					+ " slots taken). You can add slots under Courses.");
		}
	}

	// ---- Irregular students' courses ----

	/** Courses of an irregular student's program this semester, in any year level, and why they cannot take some of them. */
	public static List<CourseChoice> choices(Enrollment enrollment) throws SQLException {
		return Database.read(con -> {
			AcademicRecord record = GradeService.record(con, enrollment);
			List<CourseChoice> choices = new ArrayList<>();
			for (Course course : CourseData.list(con, new Filter(enrollment.program(), null, enrollment.term().semester(), null), true)) {
				choices.add(new CourseChoice(course, record.problem(course)));
			}
			return choices;
		});
	}

	public static void addCourse(int enrollmentID, int courseID) throws SQLException {
		Database.inTransaction(con -> {
			Enrollment enrollment = lockWithStatus(con, enrollmentID, Enrollment.COURSE_PENDING, "This student is already enrolled.");
			Course course = CourseData.find(con, courseID);
			if (course == null || !course.offered() || !course.program().equals(enrollment.program())
					|| !course.semester().equals(enrollment.term().semester())) {
				throw new RuleException("This course is not offered to this student.");
			}
			String problem = GradeService.record(con, enrollment).problem(course);
			if (problem != null) {
				throw new RuleException("This student cannot take " + course.code() + ": " + problem + ".");
			}
			int units = course.units();
			for (EnrolledCourse other : EnrollmentData.courses(con, enrollmentID)) {
				if (other.course().id() == courseID) {
					throw new RuleException("This student already has that course.");
				}
				if (course.timeSlot() != null && course.timeSlot().overlaps(other.course().timeSlot())) {
					throw new RuleException("Schedule conflict: " + other.course().code() + " " + other.course().name()
							+ " is also on " + other.course().schedule() + ".");
				}
				units += other.course().units();
			}
			int most = SettingsData.load(con).maxUnits();
			if (units > most) {
				throw new RuleException("That would be " + units + " units. The most a student can take is " + most + ".");
			}
			checkSeat(con, courseID, enrollment.term());
			EnrollmentData.addCourse(con, enrollmentID, courseID);
			return null;
		});
	}

	public static void removeCourse(int enrollmentID, int courseID) throws SQLException {
		Database.inTransaction(con -> {
			lockWithStatus(con, enrollmentID, Enrollment.COURSE_PENDING, "This student is already enrolled.");
			EnrollmentData.removeCourse(con, enrollmentID, courseID);
			return null;
		});
	}

	public static void finishCourses(int enrollmentID) throws SQLException {
		Database.inTransaction(con -> {
			Enrollment enrollment = lockWithStatus(con, enrollmentID, Enrollment.COURSE_PENDING, "This student is already enrolled.");
			List<Course> courses = EnrollmentData.courses(con, enrollmentID).stream().map(EnrolledCourse::course).toList();
			if (courses.isEmpty()) {
				throw new RuleException("Please enroll the student in at least one course first.");
			}
			EnrollmentData.setStatus(con, enrollmentID, Enrollment.ENROLLED, null);
			log(con, enrollment, "Chose a student's courses", new Lines()
					.add("Courses", String.join(", ", courses.stream().map(Course::code).toList()))
					.add("Units", courses.stream().mapToInt(Course::units).sum()).add("Semester", enrollment.term()));
			return null;
		});
	}

	// ---- Dropping a course ----

	/** Explains why a course cannot be dropped, or does nothing if it can. */
	public static void checkCanDrop(int enrolledCourseID) throws SQLException {
		Database.read(con -> checkCanDrop(con, enrolledCourseID));
	}

	private static EnrolledCourse checkCanDrop(Connection con, int enrolledCourseID) throws SQLException {
		Enrollment enrollment = enrollmentOf(con, enrolledCourseID);
		if (!enrollment.isEnrolled()) {
			throw new RuleException("You can drop a course after your enrollment is approved.");
		}
		String tooLate = SettingsData.load(con).cannotDropReason(enrollment.term(), LocalDate.now());
		if (tooLate != null) {
			throw new RuleException(tooLate);
		}
		List<EnrolledCourse> courses = EnrollmentData.courses(con, enrollment.id());
		EnrolledCourse course = courses.stream().filter(c -> c.id() == enrolledCourseID).findFirst().orElseThrow();
		if (!course.status().equals(EnrolledCourse.ACTIVE)) {
			throw new RuleException("This course was already dropped, or you already asked to drop it.");
		}
		if (course.grade() != null) {
			throw new RuleException("This course already has a grade, so it can no longer be dropped.");
		}
		if (courses.stream().filter(c -> c.status().equals(EnrolledCourse.ACTIVE)).count() < 2) {
			throw new RuleException("This is your only course left. To leave the university, please see the registrar.");
		}
		return course;
	}

	private static Enrollment enrollmentOf(Connection con, int enrolledCourseID) throws SQLException {
		Integer enrollmentID = EnrollmentData.enrollmentOfCourse(con, enrolledCourseID);
		if (enrollmentID == null) {
			throw new RuleException("This course is no longer on the list.");
		}
		return EnrollmentData.lock(con, enrollmentID);
	}

	public static void requestDrop(int enrolledCourseID, String reason) throws SQLException {
		if (reason.isBlank() || reason.length() > 255) {
			throw new RuleException(reason.isBlank() ? "Please write a reason." : "Please keep the reason under 255 characters.");
		}
		Database.inTransaction(con -> {
			Course course = checkCanDrop(con, enrolledCourseID).course();
			EnrollmentData.setCourseStatus(con, enrolledCourseID, EnrolledCourse.DROP_REQUEST, reason.trim());
			Enrollment enrollment = enrollmentOf(con, enrolledCourseID);
			Student student = StudentData.ofEnrollment(con, enrollment.id());
			ActivityLog.add(con, By.student(student), Activity.ENROLLMENT, "Asked to drop a course", student,
					new Lines().add("Course", course.code() + " " + course.name()).add("Semester", enrollment.term()).add("Reason", reason));
			return null;
		});
	}

	public static void decideDrop(DropRequest request, boolean approve) throws SQLException {
		Database.inTransaction(con -> {
			Enrollment enrollment = enrollmentOf(con, request.enrolledCourseID());
			List<EnrolledCourse> courses = EnrollmentData.courses(con, enrollment.id());
			if (courses.stream().noneMatch(c -> c.id() == request.enrolledCourseID() && c.status().equals(EnrolledCourse.DROP_REQUEST))) {
				throw new RuleException("This request was already decided.");
			}
			if (approve && courses.stream().filter(c -> !c.isDropped()).count() < 2) {
				throw new RuleException("This is the student's only course left, so it cannot be dropped.");
			}
			EnrollmentData.setCourseStatus(con, request.enrolledCourseID(),
					approve ? EnrolledCourse.DROPPED : EnrolledCourse.ACTIVE, approve ? request.reason() : null);
			log(con, enrollment, approve ? "Approved a drop request" : "Refused a drop request",
					new Lines().add("Course", request.course().code() + " " + request.course().name())
							.add("Semester", enrollment.term()).add("Student's reason", request.reason()));
			return null;
		});
		Emails.dropDecision(request.student(), request.course().code() + " " + request.course().name(), approve);
	}

	// ---- Enrolling again ----

	/** The semester this student can enroll in now. Refuses, with the reason, if they cannot. */
	public static NextTerm nextTerm(int applicantID) throws SQLException {
		return Database.read(con -> nextTerm(con, applicantID));
	}

	private static NextTerm nextTerm(Connection con, int applicantID) throws SQLException {
		Settings settings = SettingsData.load(con);
		Term term = SettingsService.openTerm(settings);
		List<Enrollment> all = EnrollmentData.ofStudent(con, applicantID);
		Enrollment last = null; // the newest semester they were really enrolled in
		for (Enrollment enrollment : all) {
			if (enrollment.isWaiting()) {
				throw new RuleException("Your application for the " + enrollment.term() + " is still being processed.");
			}
			if (enrollment.isEnrolled()) {
				if (enrollment.term().compareTo(term) >= 0) {
					throw new RuleException("You are already enrolled for the " + enrollment.term()
							+ ". Enrollment is now open for the " + term + ".");
				}
				Balance balance = PaymentService.balance(con, enrollment.id());
				if (balance.due() > 0) {
					throw new RuleException("You still owe " + Names.money(balance.due()) + " for the " + enrollment.term()
							+ ". Please pay it before enrolling again.");
				}
				List<String> open = EnrollmentData.courses(con, enrollment.id()).stream()
						.filter(c -> !c.isDropped() && c.grade() == null).map(c -> c.course().code()).toList();
				if (!open.isEmpty()) {
					throw new RuleException("Your grades for the " + enrollment.term() + " are not complete yet ("
							+ String.join(", ", open) + "). You can enroll again once they are in.");
				}
				last = last == null ? enrollment : last;
			}
		}
		if (last == null) { // only rejected so far: apply again at the same year level
			Enrollment rejected = all.get(0);
			AcademicRecord nothingYet = GradeService.record(con, applicantID, rejected.program(), term,
					Names.position(rejected.yearLevel(), term.semester()));
			String problem = blockProblem(con, nothingYet, rejected.program(), rejected.yearLevel(), term);
			return new NextTerm(term, rejected.program(), rejected.yearLevel(),
					problem == null ? rejected.type() : Enrollment.IRREGULAR, problem);
		}
		AcademicRecord record = GradeService.record(con, applicantID, last.program(), term, last.position());
		String yearLevel = yearLevelAfter(last, record);
		List<Course> offered = CourseData.list(con, new Filter(last.program(), null, term.semester(), null), true);
		if (!offered.isEmpty() && offered.stream().noneMatch(record::canProgressWith)) {
			throw new RuleException("There is nothing you can take in the " + term + ". You still need "
					+ record.describe(record.unfinished()) + ". Please enroll again when it is offered.");
		}
		String whyIrregular = whyIrregular(con, record, last, yearLevel, term);
		return new NextTerm(term, last.program(), yearLevel, whyIrregular == null ? last.type() : Enrollment.IRREGULAR, whyIrregular);
	}

	/** A student moves up after a 2nd semester, or earlier if nothing is left to take in their year. */
	private static String yearLevelAfter(Enrollment last, AcademicRecord record) {
		int year = Names.YEAR_LEVELS.indexOf(last.yearLevel());
		if (last.term().semester().equals(Term.SECOND) || record.finishedYear(Names.shortYear(last.yearLevel()))) {
			year++;
		}
		if (year < Names.YEAR_LEVELS.size()) {
			return Names.YEAR_LEVELS.get(year);
		}
		List<String> left = record.unfinished();
		if (left.isEmpty()) {
			throw new RuleException("You have finished all your courses. Please see the registrar about graduation.");
		}
		if (left.stream().noneMatch(code -> record.standing(code).canTake())) {
			throw new RuleException("You still have to complete " + record.describe(left)
					+ ". After that, please see the registrar about graduation.");
		}
		return last.yearLevel(); // stays a senior until everything is passed
	}

	/** Why a student cannot simply follow a regular block, or null if they can. */
	private static String whyIrregular(Connection con, AcademicRecord record, Enrollment last, String yearLevel, Term term)
			throws SQLException {
		List<String> behind = new ArrayList<>(record.toRetake());
		behind.addAll(record.skippedBefore(Names.position(yearLevel, term.semester())));
		if (!behind.isEmpty()) {
			return "You still need to pass " + record.describe(behind) + ".";
		}
		return blockProblem(con, record, last.program(), yearLevel, term);
	}

	/** Why a student with this record cannot take the courses of a regular block, or null if they can. */
	static String blockProblem(Connection con, AcademicRecord record, String program, String yearLevel, Term term) throws SQLException {
		List<Course> offered = CourseData.list(con, new Filter(program, Names.shortYear(yearLevel), term.semester(), null), true);
		List<Course> block = notTaken(offered, record);
		for (Course course : block) {
			String problem = record.problem(course);
			if (problem != null) {
				return "You cannot take " + course.code() + " yet: " + problem + ".";
			}
		}
		return block.isEmpty() && !offered.isEmpty() ? "You already took every course of this block." : null;
	}

	private static List<Course> notTaken(List<Course> courses, AcademicRecord record) {
		return courses.stream().filter(c -> record.standing(c.code()).canTake()).toList();
	}

	/** Asks to enroll in the current semester. The administrator approves it like a new application. */
	public static Enrollment enrollAgain(int applicantID, String type, String block) throws SQLException {
		return Database.inTransaction(con -> {
			StudentData.lock(con, applicantID); // no second request from a double click
			NextTerm next = nextTerm(con, applicantID);
			boolean regular = type.equals(Enrollment.REGULAR);
			if (regular && next.whyIrregular() != null) {
				throw new RuleException(next.whyIrregular() + " Please choose Irregular. The registrar will choose your courses with you.");
			}
			if (regular && !Names.blocks(next.program(), next.yearLevel()).contains(block)) {
				throw new RuleException("Please choose a block.");
			}
			Integer rejectedID = EnrollmentData.ofStudent(con, applicantID).stream()
					.filter(e -> e.term().equals(next.term())).map(Enrollment::id).findFirst().orElse(null);
			int id;
			if (rejectedID == null) {
				id = EnrollmentData.insert(con, applicantID, next.term(), next.yearLevel(), type, regular ? block : "N/A");
			} else {
				id = rejectedID;
				EnrollmentData.askAgain(con, id, next.yearLevel(), type, regular ? block : "N/A");
			}
			Enrollment enrollment = EnrollmentData.find(con, id);
			if (regular) {
				List<Course> courses = notTaken(CourseData.list(con, new Filter(next.program(), Names.shortYear(next.yearLevel()),
						next.term().semester(), null), true), GradeService.record(con, enrollment));
				if (courses.isEmpty()) {
					throw RegistrationService.noCourses(next.program(), next.yearLevel(), next.term());
				}
				for (Course course : courses) {
					EnrollmentData.addCourse(con, id, course.id());
				}
			}
			Student student = StudentData.ofEnrollment(con, id);
			ActivityLog.add(con, By.student(student), Activity.ENROLLMENT, "Asked to enroll again", student, ActivityLog.lines(enrollment));
			return enrollment;
		});
	}
}
