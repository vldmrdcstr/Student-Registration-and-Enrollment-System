package sers.ui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import sers.model.Course;
import sers.model.Teacher;
import sers.ui.look.Choice;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.ui.parts.Page;
import sers.util.Names;

/** Every course with a box to tick, for choosing what a teacher teaches. Searching never changes what is ticked. */
final class CourseTicks extends JPanel {

	private final Teacher teacher;
	private final List<Course> courses;
	private final Set<Integer> before = new LinkedHashSet<>(), ticked = new LinkedHashSet<>();
	private final TextBox search = new TextBox("Search courses or instructors");
	private final Choice<String> program = Page.programs(), semester = Page.semesters();
	private final JPanel rows = Stack.down(10);
	private final JScrollPane scroll = Scroll.down(rows, java.awt.Color.WHITE);
	private final JLabel count = Theme.label("", Theme.strong(14), Theme.TEXT);

	CourseTicks(Teacher teacher, List<Course> courses) {
		super(new BorderLayout(0, 12));
		this.teacher = teacher;
		this.courses = courses;
		setOpaque(false);
		courses.stream().filter(this::isTheirs).forEach(c -> before.add(c.id()));
		ticked.addAll(before);
		search.onChange(this::fill);
		program.addActionListener(e -> fill());
		semester.addActionListener(e -> fill());
		JPanel tools = Stack.across(10);
		tools.add(search, Stack.GROW);
		tools.add(program);
		tools.add(semester);
		rows.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 8));
		scroll.setPreferredSize(new Dimension(660, 360));
		scroll.setBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.LINE));
		add(tools, BorderLayout.NORTH);
		add(scroll, BorderLayout.CENTER);
		add(count, BorderLayout.SOUTH);
		fill();
	}

	private boolean isTheirs(Course c) {
		return c.teacherID() != null && c.teacherID() == teacher.id();
	}

	Set<Integer> before() {
		return before;
	}

	Set<Integer> after() {
		return ticked;
	}

	private void fill() {
		String wantedProgram = Page.chosen(program), wantedSemester = Page.chosen(semester);
		String words = search.getText().trim().toLowerCase(Locale.ROOT);
		rows.removeAll();
		for (Course c : courses) {
			String title = c.code() + "  " + c.name(), who = isTheirs(c) ? "" : ". Now: " + c.instructor();
			if ((wantedProgram == null || c.program().equals(wantedProgram)) && (wantedSemester == null || c.semester().equals(wantedSemester))
					&& (title + " " + c.instructor()).toLowerCase(Locale.ROOT).contains(words)) {
				TickBox box = new TickBox(title, ticked.contains(c.id()));
				box.setFont(Theme.strong(15));
				box.addActionListener(e -> {
					if (box.isSelected()) {
						ticked.add(c.id());
					} else {
						ticked.remove(c.id());
					}
					count();
				});
				JLabel below = Theme.label(Names.programCode(c.program()) + " " + c.yearLevel() + ", " + c.semester() + (c.offered() ? "" : " (closed)")
						+ ", " + c.day() + " " + c.time() + who, Theme.text(14), Theme.MUTED);
				below.setBorder(BorderFactory.createEmptyBorder(0, 34, 0, 0));
				rows.add(Stack.down(0, box, below));
			}
		}
		if (rows.getComponentCount() == 0) {
			rows.add(Theme.label("Nothing matches.", Theme.text(15), Theme.MUTED));
		}
		count();
		rows.revalidate();
		rows.repaint();
		scroll.getVerticalScrollBar().setValue(0);
	}

	private void count() {
		count.setText(ticked.isEmpty() ? "No courses chosen" : Names.count(ticked.size(), "course", "courses") + " chosen");
	}
}
