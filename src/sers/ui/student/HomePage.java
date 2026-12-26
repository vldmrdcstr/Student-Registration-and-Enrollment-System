package sers.ui.student;

import java.awt.Component;
import java.sql.SQLException;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.JPanel;

import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.NextTerm;
import sers.model.Settings;
import sers.service.EnrollmentService;
import sers.service.PaymentService;
import sers.service.RuleException;
import sers.service.SettingsService;
import sers.ui.look.Card;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.parts.Paper;
import sers.util.Names;

/** The timetable, the fees, and what a student can do next. */
final class HomePage extends Page {

	private static final int WIDTH = 600; // of the texts, until the window says how wide they really are

	HomePage(StudentWindow window) {
		super(window);
	}

	@Override
	public String title() {
		String name = window.student().firstName();
		return name == null || name.isBlank() ? "Welcome" : "Welcome, " + name.trim();
	}

	@Override
	public void refresh() throws SQLException {
		Enrollment enrollment = window.enrollment();
		List<Course> courses = EnrollmentService.courses(enrollment.id()).stream().filter(c -> !c.isDropped()).map(EnrolledCourse::course).toList();
		JPanel main = Stack.down(20);
		if (!enrollment.isEnrolled()) {
			main.add(status(enrollment));
		}
		if (!enrollment.isRejected()) {
			main.add(timetable(enrollment, courses));
		}
		Card fees = FeeCard.of(this, PaymentService.balance(enrollment.id()), true);
		Component next = nextSemester();
		if (enrollment.isEnrolled()) {
			Card certificate = card("Certificate of Registration", "Shows your courses and fees for this semester.",
					new FlatButton("View and print", Kind.PLAIN, () -> window.go(StudentWindow.CERTIFICATE)));
			fill(main, fees, certificate, next);
		} else {
			fill(main, fees, next);
		}
	}

	/** Why the student is not enrolled in this semester yet. */
	private static Card status(Enrollment enrollment) {
		String title, text;
		if (enrollment.isRejected()) {
			title = "Your application was not accepted";
			text = enrollment.note() == null ? "Please ask the registrar about the reason." : "The reason: " + enrollment.note();
		} else if (enrollment.status().equals(Enrollment.COURSE_PENDING)) {
			title = "You are accepted";
			text = "The registrar will choose your courses with you. They show here after that.";
		} else {
			title = "Your application is waiting for approval";
			text = "The registrar has to check it first. " + (enrollment.isRegular() ? "These are the classes you will get."
					: "After that, the registrar will choose your courses with you.");
		}
		return Card.down(6, Theme.heading(title), new Para(text, WIDTH, Theme.text(15), Theme.MUTED));
	}

	private Card timetable(Enrollment enrollment, List<Course> courses) {
		Week week = new Week(courses);
		String place = "BS " + Names.shortProgram(enrollment.program()) + ", " + Names.shortYear(enrollment.yearLevel())
				+ (enrollment.isRegular() ? ", Block " + enrollment.block() : ", Irregular");
		JPanel head = Stack.across(16);
		head.add(Stack.down(2, Theme.heading("Your classes each week"), Theme.label(place, Theme.text(14), Theme.MUTED)), Stack.GROW);
		if (!week.isEmpty()) {
			head.add(Stack.top(new FlatButton("Print", Kind.LINK, () -> print(place, courses))));
		}
		JPanel parts = Stack.down(16, head);
		if (courses.isEmpty()) {
			parts.add(new Para("You have no classes yet.", WIDTH, Theme.text(15), Theme.MUTED));
		}
		if (!week.isEmpty()) {
			parts.add(week);
		}
		notes(week, parts);
		return Card.down(0, parts);
	}

	/** What the timetable cannot show well. */
	private static void notes(Week week, JPanel parts) {
		if (!week.sameTime().isEmpty()) {
			parts.add(new Para("Some of your classes are at the same time: " + week.sameTime() + ". Please ask the registrar what to do.", WIDTH,
					Theme.text(14), Theme.BAD));
		}
		if (!week.unplaced().isEmpty()) {
			parts.add(new Para("Without a day and time yet: " + week.unplaced().stream().map(c -> c.code() + " " + c.name())
					.collect(Collectors.joining(", ")) + ".", WIDTH, Theme.text(14), Theme.MUTED));
		}
	}

	private void print(String place, List<Course> courses) {
		Week week = new Week(courses);
		JPanel sheet = Stack.down(18, Stack.down(4, Theme.label("Class schedule, " + window.enrollment().term(), Theme.title(24), Theme.BROWN),
				Theme.label(window.student().lastFirst() + " (" + window.student().studentID() + ")", Theme.strong(16), Theme.TEXT),
				Theme.label(place, Theme.text(14), Theme.MUTED)), week);
		notes(week, sheet);
		Paper.print(window, "Class schedule", sheet);
	}

	/** Enrolling again, or why that is not possible yet. */
	private Component nextSemester() throws SQLException {
		List<Enrollment> all = EnrollmentService.ofStudent(window.student().id());
		Enrollment newest = all.get(0);
		Settings settings = SettingsService.current();
		String title = newest.isRejected() ? "Apply again" : "Next semester";
		if (newest.isEnrolled() && newest.term().compareTo(settings.term()) >= 0) {
			return card(title, "You can enroll again when the next semester opens, all your fees are paid and all your grades are in.",
					left(new FlatButton("See your grades", Kind.LINK, window::showGrades)));
		}
		try {
			NextTerm next = EnrollmentService.nextTerm(window.student().id());
			return card(title, "Enrollment for the " + next.term() + " is open.",
					new FlatButton(newest.isRejected() ? "Apply again" : "Enroll now", Kind.MAIN, () -> EnrollForm.show(window)));
		} catch (RuleException e) {
			return card(title, e.getMessage());
		}
	}
}
