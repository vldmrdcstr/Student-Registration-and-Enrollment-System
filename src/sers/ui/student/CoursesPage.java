package sers.ui.student;

import java.awt.BorderLayout;
import java.awt.Component;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingConstants;

import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Grades;
import sers.model.TermGrades;
import sers.service.EnrollmentService;
import sers.service.GradeService;
import sers.ui.look.Card;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.NoteBox;
import sers.ui.look.Para;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Tabs;
import sers.ui.look.Theme;
import sers.ui.parts.GradeSlip;
import sers.util.Names;

/** The courses of one semester on the first tab, and the grades of every semester on the second. */
final class CoursesPage extends Page {

	private static final int WIDTH = 600;

	private final Tabs tabs = new Tabs(number -> showTab(), "This semester", "My grades");
	private final JPanel content = new JPanel(new BorderLayout());

	CoursesPage(StudentWindow window) {
		super(window);
		content.setOpaque(false);
		add(tabs, BorderLayout.NORTH);
		add(content, BorderLayout.CENTER);
	}

	void showGrades() {
		tabs.choose(1);
	}

	private void showTab() {
		window.attempt(this::refresh);
	}

	@Override
	public void refresh() throws SQLException {
		Component shown = tabs.chosen() == 0 ? courses() : grades();
		content.removeAll();
		content.add(Scroll.down(Stack.top(shown), Theme.GROUND));
		revalidate();
		repaint();
	}

	// ---- This semester ----

	private Component courses() throws SQLException {
		List<EnrolledCourse> courses = EnrollmentService.courses(window.enrollment().id());
		if (courses.isEmpty()) {
			return message("No courses yet", window.enrollment().status().equals(Enrollment.REJECTED) ? "Your application was not accepted."
					: "The registrar will choose your courses with you after your application is accepted.");
		}
		PlainTable table = new PlainTable().column("Course", 30).column("Schedule", 20).column("Room", 12).column("Instructor", 15)
				.number("Units", 6).number("", 18);
		for (EnrolledCourse c : courses) {
			Course course = c.course();
			table.row(new TwoLines(course.name(), course.code()), new TwoLines(course.day(), course.time()), course.room(), course.instructor(),
					course.units(), state(c));
		}
		List<EnrolledCourse> kept = courses.stream().filter(c -> !c.isDropped()).toList();
		table.total(Names.count(kept.size(), "course", "courses"), null, null, null, kept.stream().mapToInt(c -> c.course().units()).sum());
		return table.inCard(null);
	}

	/** The grade, what happens to the course, or the button to drop it. */
	private Object state(EnrolledCourse c) {
		if (c.isDropped()) {
			return "Dropped";
		}
		if (c.grade() != null) {
			return new TwoLines(c.grade(), c.result());
		}
		if (c.status().equals(EnrolledCourse.DROP_REQUEST)) {
			return new TwoLines("Asked to drop", "Waiting for a decision");
		}
		return window.enrollment().isEnrolled() ? new FlatButton("Ask to drop", Kind.PLAIN, () -> askToDrop(c)) : "";
	}

	private void askToDrop(EnrolledCourse c) {
		window.attempt(() -> {
			EnrollmentService.checkCanDrop(c.id());
			Course course = c.course();
			NoteBox reason = new NoteBox(420, 110);
			reason.getAccessibleContext().setAccessibleName("Reason");
			JPanel form = Stack.down(8, new Para(course.name() + ", " + course.instructor() + ", " + Names.count(course.units(), "unit", "units"), 420,
					Theme.text(15), Theme.MUTED), Theme.label("Reason", Theme.strong(15), Theme.TEXT), reason,
					Theme.label("The registrar will read it and decide.", Theme.text(14), Theme.MUTED));
			boolean sent = Popup.ask(window, "Ask to drop " + course.code() + "?", form, "Send request", Kind.MAIN, () -> {
				EnrollmentService.requestDrop(c.id(), reason.getText());
				return null;
			});
			window.update();
			if (sent) {
				window.say("Your request to drop " + course.code() + " was sent.", null);
			}
		});
	}

	// ---- My grades ----

	private Component grades() throws SQLException {
		List<TermGrades> history = GradeService.history(window.student().id());
		if (history.isEmpty()) {
			return message("No grades yet", "You will see your grades here once you are enrolled.");
		}
		List<EnrolledCourse> all = new ArrayList<>();
		history.forEach(term -> all.addAll(term.courses()));
		JPanel cards = Stack.down(20);
		String average = Grades.average(all);
		cards.add(Card.down(4, Theme.heading("General weighted average"), Theme.label(average.equals("-") ? "No grades yet" : average, Theme.title(30),
				Theme.BROWN), new Para("1.00 is the highest grade and 3.00 the lowest pass. 5.00 is failed, and INC is incomplete.", WIDTH, Theme.text(14),
						Theme.MUTED)));
		for (TermGrades term : history) {
			cards.add(card(term));
		}
		return cards;
	}

	private Card card(TermGrades term) {
		String name = term.term().semester() + " " + term.term().schoolYear();
		if (!term.hasGrades()) {
			return message(name, "No grades yet. They show here once the school enters them.");
		}
		PlainTable table = new PlainTable().column("Course", 50).number("Units", 10).number("Grade", 10).number("Result", 20);
		int units = 0;
		for (EnrolledCourse c : term.courses()) {
			boolean bad = c.grade() != null && !c.isDropped() && !c.isPassed();
			table.row(new TwoLines(c.course().name(), c.course().code()), c.course().units(), c.grade() == null ? "" : c.grade(),
					bad ? right(c.result()) : c.result());
			units += c.isDropped() ? 0 : c.course().units();
		}
		return table.total("Weighted average", units, Grades.average(term.courses())).inCard(name,
				new FlatButton("Print grade slip", Kind.PLAIN, () -> GradeSlip.show(window, window.student(), term)));
	}

	private static Component right(String text) {
		var label = PlainTable.colored(text, Theme.BAD);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		return label;
	}

	private static Card message(String title, String text) {
		return Card.down(4, Theme.heading(title), new Para(text, WIDTH, Theme.text(15), Theme.MUTED));
	}
}
