package sers.ui.admin;

import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import sers.model.Course;
import sers.model.Teacher;
import sers.model.Term;
import sers.service.CourseService;
import sers.service.TeacherService;
import sers.ui.look.Choice;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.ui.parts.MenuWindow;
import sers.util.Checks;
import sers.util.Names;

/** The form for a new course, or for changing one. */
final class CourseForm {

	/** Somebody to choose as the instructor. The teacher is null for "To be announced" and for a name without an account. */
	private record Person(Integer teacherID, String name, String shown) {
	}

	private static final List<String> DAYS = List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");
	private static final List<String> UNITS = List.of("2", "3");

	private final Choice<String> program = box(Names.PROGRAMS), year = box(Courses.YEARS), semester = box(List.of(Term.FIRST, Term.SECOND)),
			units = box(UNITS), day = box(DAYS);
	private final TextBox code = new TextBox(""), name = new TextBox(""), room = new TextBox(""),
			time = new TextBox("08:00 AM - 10:00 AM"), fee = new TextBox(""), slots = new TextBox("");
	private final TickBox offered = new TickBox("Open to students", true);
	private final Choice<Person> instructor = new Choice<>(List.of(), Person::shown);

	/** Only teachers with an open account can be chosen, and whoever the course has now. */
	private CourseForm(Course old, List<Teacher> teachers) {
		if (old != null && old.teacherID() == null && !old.instructor().equals(Course.TO_BE_ANNOUNCED)) {
			boolean same = teachers.stream().anyMatch(t -> t.name().equalsIgnoreCase(old.instructor()));
			instructor.addItem(new Person(null, old.instructor(), old.instructor() + (same ? " (no account)" : "")));
		}
		instructor.addItem(new Person(null, Course.TO_BE_ANNOUNCED, Course.TO_BE_ANNOUNCED));
		for (Teacher t : teachers) {
			boolean now = old != null && old.teacherID() != null && old.teacherID() == t.id();
			if (t.active() || now) {
				boolean twice = teachers.stream().filter(x -> x.name().equalsIgnoreCase(t.name())).count() > 1;
				Person item = new Person(t.id(), t.name(), t.name() + (twice ? " (" + t.username() + ")" : ""));
				instructor.addItem(item);
				if (now) {
					instructor.setSelectedItem(item);
				}
			}
		}
		instructor.setPrototypeDisplayValue(new Person(null, "", "")); // a long name does not make the form wider
	}

	/** Returns the saved course, or null if the user cancelled. The course to change is null for a new one. */
	static Course show(MenuWindow window, Course old) {
		List<Teacher> teachers = new ArrayList<>();
		if (!window.attempt(() -> teachers.addAll(TeacherService.list()))) {
			return null;
		}
		CourseForm form = new CourseForm(old, teachers);
		form.fill(old);
		Course[] saved = new Course[1];
		Popup.ask(window, old == null ? "Add a course" : "Edit " + old.code(), form.layout(), "Save", Kind.MAIN, () -> {
			Course course = CourseService.check(form.typed(old));
			List<String> warnings = CourseService.warnings(course);
			if (!warnings.isEmpty()) {
				if (!Popup.confirm(window, "Please check this schedule", few(warnings), "Save it anyway")) {
					return "";
				}
			}
			CourseService.save(course);
			saved[0] = course;
			return null;
		});
		return saved[0];
	}

	/** The first five, and how many more there are. */
	static String few(List<String> warnings) {
		return String.join("\n", warnings.subList(0, Math.min(5, warnings.size())))
				+ (warnings.size() > 5 ? "\n...and " + (warnings.size() - 5) + " more" : "");
	}

	private static Choice<String> box(List<String> items) {
		List<String> choices = new ArrayList<>(List.of("")); // so nothing is chosen by accident
		choices.addAll(items);
		return new Choice<>(choices, item -> item.isEmpty() ? "Choose" : Names.shortProgram(item));
	}

	private JPanel layout() {
		JPanel grid = new JPanel(new GridLayout(0, 3, 16, 12));
		grid.setOpaque(false);
		field(grid, "Program", program);
		field(grid, "Year level", year);
		field(grid, "Semester", semester);
		field(grid, "Course code", code);
		field(grid, "Course name", name);
		field(grid, "Instructor", instructor);
		field(grid, "Day", day);
		field(grid, "Time", time);
		field(grid, "Room", room);
		field(grid, "Units", units);
		field(grid, "Fee (Php)", fee);
		field(grid, "Slots", slots);
		grid.add(offered);
		return grid;
	}

	private static void field(JPanel grid, String text, JComponent field) {
		JLabel label = Theme.label(text, Theme.strong(14), Theme.TEXT);
		label.setLabelFor(field);
		grid.add(Stack.down(4, label, field));
	}

	private void fill(Course c) {
		if (c == null) {
			slots.setText(String.valueOf(CourseService.DEFAULT_SLOTS));
			return;
		}
		select(program, c.program());
		select(year, c.yearLevel());
		select(semester, c.semester());
		select(units, String.valueOf(c.units()));
		select(day, c.day());
		code.setText(c.code());
		name.setText(c.name());
		time.setText(c.time());
		room.setText(c.room());
		fee.setText(String.valueOf(c.fee()));
		slots.setText(String.valueOf(c.slots()));
		offered.setSelected(c.offered());
	}

	/** Also works for a value that is not on the list, so opening the form never changes the course. */
	private static void select(Choice<String> box, String value) {
		box.setSelectedItem(value);
		if (!value.equals(box.getSelectedItem())) {
			box.addItem(value);
			box.setSelectedItem(value);
		}
	}

	private Course typed(Course old) {
		return new Course(old == null ? 0 : old.id(), program.chosen(), code.getText(), name.getText(), semester.chosen(), year.chosen(),
				instructor.chosen().name(), Checks.amount(units.chosen()), day.chosen(), time.getText(), room.getText(), Checks.amount(fee.getText()),
				Checks.amount(slots.getText()), offered.isSelected(), 0,
				instructor.chosen().teacherID());
	}
}
