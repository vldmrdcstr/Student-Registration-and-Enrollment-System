package sers.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

import sers.data.CourseData;
import sers.data.Database;
import sers.data.EnrollmentData;
import sers.data.SettingsData;
import sers.data.StudentData;
import sers.model.Balance;
import sers.model.Course;
import sers.model.DropRequest;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.model.Metrics;
import sers.model.NextTerm;
import sers.model.Settings;
import sers.model.Student;
import sers.model.Term;
import sers.util.Names;

/** Everything that happens to an enrollment: approval, courses, dropping, and enrolling again next semester. */
public final class EnrollmentService {

	private EnrollmentService() {
	}

	// ---- Lists ----

	public static List<EnrollmentRow> list(String status, Filter filter) throws SQLException {
		return Database.read(con -> EnrollmentData.list(con, status, filter));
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

	/** Dashboard counts for the current school year. A null semester means both. */
	public static Metrics metrics(String semester) throws SQLException {
		return Database.read(con -> EnrollmentData.metrics(con, SettingsData.load(con).term().schoolYear(), semester));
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
				for (EnrolledCourse taken : courses) {
					checkSeat(con, taken.course().id(), enrollment.term());
				}
			}
			EnrollmentData.setStatus(con, enrollmentID, enrollment.isRegular() ? Enrollment.ENROLLED : Enrollment.COURSE_PENDING, null);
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
			return enrollment;
		});
		Emails.rejected(Database.read(con -> StudentData.ofEnrollment(con, enrollmentID)), rejected, note);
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

	/** Courses an irregular student can choose from: any year level of their program, this semester. */
	public static List<Course> choices(Enrollment enrollment) throws SQLException {
		return Database.read(con -> CourseData.list(con,
				new Filter(enrollment.program(), null, enrollment.term().semester(), null), true));
	}

	public static void addCourse(int enrollmentID, int courseID) throws SQLException {
		Database.inTransaction(con -> {
			Enrollment enrollment = lockWithStatus(con, enrollmentID, Enrollment.COURSE_PENDING, "This student is already enrolled.");
			Course course = CourseData.find(con, courseID);
			if (course == null || !course.offered() || !course.program().equals(enrollment.program())
					|| !course.semester().equals(enrollment.term().semester())) {
				throw new RuleException("This course is not offered to this student.");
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
			lockWithStatus(con, enrollmentID, Enrollment.COURSE_PENDING, "This student is already enrolled.");
			if (EnrollmentData.courses(con, enrollmentID).isEmpty()) {
				throw new RuleException("Please enroll the student in at least one course first.");
			}
			EnrollmentData.setStatus(con, enrollmentID, Enrollment.ENROLLED, null);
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
			throw new RuleException("Please select an Active course only.");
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
			checkCanDrop(con, enrolledCourseID);
			EnrollmentData.setCourseStatus(con, enrolledCourseID, EnrolledCourse.DROP_REQUEST, reason.trim());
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
					throw new RuleException("You still owe Php " + balance.due() + " for the " + enrollment.term()
							+ ". Please pay it before enrolling again.");
				}
				last = last == null ? enrollment : last;
			}
		}
		if (last == null) { // only rejected so far: apply again at the same year level
			Enrollment rejected = all.get(0);
			return new NextTerm(term, rejected.program(), rejected.yearLevel(), rejected.type());
		}
		return new NextTerm(term, last.program(), yearLevelAfter(last), last.type());
	}

	/** Finishing a 2nd semester moves the student up one year. */
	static String yearLevelAfter(Enrollment last) {
		int year = Names.YEAR_LEVELS.indexOf(last.yearLevel());
		if (last.term().semester().equals(Term.SECOND)) {
			year++;
		}
		if (year >= Names.YEAR_LEVELS.size()) {
			throw new RuleException("You have finished your last semester. Please see the registrar about graduation.");
		}
		return Names.YEAR_LEVELS.get(year);
	}

	/** Asks to enroll in the current semester. The administrator approves it like a new application. */
	public static Enrollment enrollAgain(int applicantID, String type, String block) throws SQLException {
		return Database.inTransaction(con -> {
			StudentData.lock(con, applicantID); // no second request from a double click
			NextTerm next = nextTerm(con, applicantID);
			boolean regular = type.equals(Enrollment.REGULAR);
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
			if (regular && EnrollmentData.addRegularCourses(con, id, next.program(), Names.shortYear(next.yearLevel()),
					next.term().semester()) == 0) {
				throw RegistrationService.noCourses(next.program(), next.yearLevel(), next.term());
			}
			return EnrollmentData.find(con, id);
		});
	}
}
