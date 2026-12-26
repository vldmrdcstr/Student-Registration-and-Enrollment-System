package sers.ui.admin;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JPanel;

import sers.model.Course;
import sers.model.CourseChoice;
import sers.model.EnrolledCourse;
import sers.model.EnrollmentRow;
import sers.service.EnrollmentService;
import sers.service.PaymentService;
import sers.service.SettingsService;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.parts.ListPage;
import sers.util.Names;

/** Where the administrator chooses the courses of one irregular student. */
final class Picker extends ListPage<CourseChoice> {

	private final Runnable back;
	private final JLabel name = Theme.label("", Theme.strong(19), Theme.TEXT);
	private final JLabel about = Theme.label("", Theme.text(14), Theme.MUTED);
	private final FlatButton finish = new FlatButton("Finish and enroll", Kind.MAIN, this::finish);
	private EnrollmentRow student;
	private List<EnrolledCourse> mine = List.of();
	private int mostUnits;

	Picker(AdminWindow window, Runnable back) {
		super(window, c -> c.course().id(), "Search by course", "There are no courses to choose",
				"This program has no courses in this semester. You can add them under Courses.", List.of());
		this.back = back;
		list.twoLines("Course", 28, c -> c.course().name(), c -> c.course().code())
				.column("Year", 7, c -> year(c.course().yearLevel()))
				.twoLines("Schedule", 21, c -> c.course().day(), c -> c.course().time())
				.number("Units", 7, c -> c.course().units()).wideOnly()
				.column("Seats", 9, c -> c.course().seats()).wideOnly()
				.column("Status", 20, this::status)
				.onOpen(this::change);
		JPanel top = Stack.across(16, new FlatButton("Back to the list", Kind.PLAIN, back), Stack.down(0, name, about));
		Stack.space(top);
		top.add(finish);
		BorderLayout layout = (BorderLayout) getLayout();
		JPanel tools = (JPanel) layout.getLayoutComponent(BorderLayout.NORTH);
		add(Stack.down(16, top, tools), BorderLayout.NORTH);
	}

	void open(EnrollmentRow student) throws SQLException {
		this.student = student;
		name.setText(student.student().lastFirst());
		about.setText("BS " + Names.shortProgram(student.enrollment().program()) + ", " + Names.shortYear(student.enrollment().yearLevel())
				+ ", " + student.enrollment().term());
		search.setText("");
		refresh();
	}

	@Override
	protected List<CourseChoice> load() throws SQLException {
		mostUnits = SettingsService.current().maxUnits();
		mine = EnrollmentService.courses(student.enrollment().id());
		finish.setEnabled(!mine.isEmpty());
		return EnrollmentService.choices(student.enrollment());
	}

	private boolean has(Course course) {
		return mine.stream().anyMatch(c -> c.course().id() == course.id());
	}

	private String status(CourseChoice c) {
		if (has(c.course())) {
			return "Added";
		}
		if (c.problem() != null) {
			String problem = c.problem().replaceFirst("^already ", "");
			return problem.substring(0, 1).toUpperCase() + problem.substring(1);
		}
		return c.course().isFull() ? "Full" : "Can be added";
	}

	@Override
	protected void describe(CourseChoice c, Details to) {
		Course course = c.course();
		boolean added = has(course);
		to.title(course.name(), course.code()).row("Instructor", course.instructor()).row("Room", course.room())
				.row("Time", course.day() + ", " + course.time()).row("Units", course.units()).row("Seats taken", course.taken() + " of " + course.slots()).row("Fee", Names.money(course.fee()))
				.row("Status", status(c));
		to.buttons(new FlatButton(added ? "Remove this course" : "Add this course", added ? Kind.DANGER : Kind.PLAIN, this::change));

		int units = mine.stream().mapToInt(m -> m.course().units()).sum();
		int fees = mine.stream().mapToInt(EnrolledCourse::fee).sum();
		to.heading("Chosen so far");
		if (mine.isEmpty()) {
			to.note("No courses yet. Add at least one.");
		}
		for (EnrolledCourse m : mine) {
			to.row(m.course().code() + " " + m.course().name(), Names.count(m.course().units(), "unit", "units"));
		}
		to.row("Units", units + " of at most " + mostUnits).row("Total with other fees", Names.money(fees + PaymentService.MISCELLANEOUS));
	}

	/** Adds the selected course, or takes it off again. */
	private void change() {
		CourseChoice choice = list.selected();
		if (choice == null) {
			return;
		}
		Course course = choice.course();
		int enrollmentID = student.enrollment().id();
		boolean remove = has(course);
		if (remove && !Popup.confirm(window, "Remove this course?", student.student().lastFirst() + " already has " + course.code() + " "
				+ course.name() + ".", "Remove")) {
			return;
		}
		boolean done = window.attempt(() -> {
			if (remove) {
				EnrollmentService.removeCourse(enrollmentID, course.id());
			} else {
				EnrollmentService.addCourse(enrollmentID, course.id());
			}
		});
		window.attempt(this::refresh);
		if (done) {
			window.say(course.code() + " " + course.name() + (remove ? " was removed." : " was added."), null);
		}
	}

	private void finish() {
		if (!Popup.confirm(window, "Enroll this student?", student.student().lastFirst() + " will be enrolled in "
				+ Names.count(mine.size(), "course", "courses") + ". You cannot change the courses here after that.", "Enroll")) {
			return;
		}
		if (window.attempt(() -> EnrollmentService.finishCourses(student.enrollment().id()))) {
			back.run();
			window.say(student.student().lastFirst() + " is enrolled.", null);
		} else {
			window.attempt(this::refresh);
		}
	}
}
