package sers.ui.teacher;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;

import sers.model.ClassList;
import sers.model.Course;
import sers.model.Term;
import sers.service.SettingsService;
import sers.service.TeacherService;
import sers.ui.look.Card;
import sers.ui.look.Choice;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.parts.Page;
import sers.ui.parts.Week;
import sers.util.Names;

/** The teacher's timetable, and the classes that still need grades. */
final class HomePage extends Page {

	private static final int WIDTH = 600; // of the texts, until the window says how wide they really are
	private static final int SIDE = 340, NARROW = 290;

	private final TeacherWindow teacher;
	private final JPanel left = Stack.down(20);
	private final JPanel right = new JPanel(new BorderLayout()) {
		@Override
		public Dimension getPreferredSize() {
			return new Dimension(side, super.getPreferredSize().height);
		}
	};
	private int side = SIDE;
	private Term chosen; // null means the semester that is open

	HomePage(TeacherWindow window) {
		super(window);
		teacher = window;
		right.setOpaque(false);
		JPanel columns = new JPanel(new BorderLayout(24, 0));
		columns.setOpaque(false);
		columns.add(Stack.top(left), BorderLayout.CENTER);
		columns.add(right, BorderLayout.EAST);
		add(Scroll.down(columns, Theme.GROUND));
	}

	@Override
	public String title() {
		return "Welcome, " + teacher.teacher().name();
	}

	@Override
	public void fit(boolean compact) {
		side = compact ? NARROW : SIDE;
	}

	@Override
	public void refresh() throws SQLException {
		Term open = SettingsService.current().term();
		List<Term> terms = Stream.concat(Stream.of(open), teacher.classes().stream().map(ClassList::term)).distinct()
				.sorted((a, b) -> b.compareTo(a)).toList();
		if (chosen == null || !terms.contains(chosen)) {
			chosen = open;
		}
		left.removeAll();
		left.add(timetable(terms, coursesIn(chosen, open)));
		right.removeAll();
		right.add(Stack.top(missing()));
		revalidate();
		repaint();
	}

	/** Classes with students in that semester. For the open one also courses nobody is in yet. */
	private List<Course> coursesIn(Term term, Term open) throws SQLException {
		List<Course> courses = new ArrayList<>(teacher.classes().stream().filter(c -> c.term().equals(term)).map(ClassList::course).toList());
		if (term.equals(open)) {
			TeacherService.courses().stream().filter(c -> c.offered() && c.semester().equals(term.semester())
					&& c.teacherID() != null && c.teacherID() == teacher.teacher().id()
					&& courses.stream().noneMatch(x -> x.id() == c.id())).forEach(courses::add);
		}
		return courses;
	}

	private Card timetable(List<Term> terms, List<Course> courses) {
		JPanel head = Stack.across(16);
		head.add(Stack.down(2, Theme.heading("Your classes each week"),
				Theme.label((terms.size() > 1 ? "" : chosen + ", ") + Names.count(courses.size(), "class", "classes"), Theme.text(14), Theme.MUTED)),
				Stack.GROW);
		if (terms.size() > 1) {
			Choice<Term> term = new Choice<>(terms, Term::toString);
			term.getAccessibleContext().setAccessibleName("Semester");
			term.setSelectedItem(chosen);
			term.addActionListener(e -> {
				chosen = term.chosen();
				window.attempt(this::refresh);
			});
			head.add(term);
		}
		JPanel parts = Stack.down(16, head);
		if (courses.isEmpty()) {
			parts.add(new Para("You have no classes in this semester. The administrator chooses which courses you teach.", WIDTH, Theme.text(15),
					Theme.MUTED));
		}
		Week week = new Week(courses);
		if (!week.isEmpty()) {
			parts.add(week);
		}
		week.addNotes(parts, "the administrator");
		return Card.down(0, parts);
	}

	/** Every class without all grades, whatever the semester. */
	private Card missing() {
		JLabel heading = Theme.heading("Grades to fill in");
		heading.setBorder(BorderFactory.createEmptyBorder(0, 0, 10, 0));
		JPanel rows = Stack.down(0, heading);
		for (ClassList c : teacher.classes()) {
			if (!c.isGraded()) {
				JPanel row = Stack.down(2, new Para(c.course().name(), 200, Theme.strong(15), Theme.TEXT),
						new Para(c.course().code() + ", " + Names.programCode(c.course().program()) + ", " + c.term(), 200, Theme.text(14), Theme.MUTED),
						new Para(c.graded() + " of " + c.students() + " graded", 200, Theme.text(14), Theme.MUTED));
				FlatButton button = new FlatButton("Enter grades", Kind.LINK, () -> teacher.openGrades(c));
				button.getAccessibleContext().setAccessibleName("Enter grades of " + c.course().name());
				JPanel link = Stack.across(0, button);
				Stack.space(link);
				row.add(link);
				row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SOFT_LINE),
						BorderFactory.createEmptyBorder(12, 0, 12, 0)));
				rows.add(row);
			}
		}
		if (rows.getComponentCount() == 1) {
			rows.add(new Para(teacher.classes().isEmpty() ? "None of your courses has enrolled students yet." : "All your grades are in.", 200,
					Theme.text(15), Theme.MUTED));
		}
		return Card.down(0, rows);
	}
}
