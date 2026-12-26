package sers.ui.admin;

import java.awt.GridLayout;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import sers.model.Course;
import sers.model.Term;
import sers.service.CourseService;
import sers.ui.look.Choice;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.util.Checks;
import sers.util.Names;

/** The form for a new course, or for changing one. */
final class CourseForm {

	private static final List<String> DAYS = List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday");
	private static final List<String> UNITS = List.of("2", "3");

	private final Choice<String> program = box(Names.PROGRAMS), year = box(Courses.YEARS), semester = box(List.of(Term.FIRST, Term.SECOND)),
			units = box(UNITS), day = box(DAYS);
	private final TextBox code = new TextBox(""), name = new TextBox(""), instructor = new TextBox(""), room = new TextBox(""),
			time = new TextBox("08:00 AM - 10:00 AM"), fee = new TextBox(""), slots = new TextBox("");
	private final TickBox offered = new TickBox("Open to students", true);

	private CourseForm() {
	}

	/** Returns the saved course, or null if the user cancelled. The course to change is null for a new one. */
	static Course show(AdminWindow window, Course old) {
		CourseForm form = new CourseForm();
		form.fill(old);
		Course[] saved = new Course[1];
		Popup.ask(window, old == null ? "Add a course" : "Edit " + old.code(), form.layout(), "Save", Kind.MAIN, () -> {
			Course course = CourseService.check(form.typed(old));
			List<String> warnings = CourseService.warnings(course);
			if (!warnings.isEmpty()) {
				String more = warnings.size() > 5 ? "\n...and " + (warnings.size() - 5) + " more" : "";
				if (!Popup.confirm(window, "Please check this schedule", String.join("\n", warnings.subList(0, Math.min(5, warnings.size())))
						+ more, "Save it anyway")) {
					return "";
				}
			}
			CourseService.save(course);
			saved[0] = course;
			return null;
		});
		return saved[0];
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
		instructor.setText(c.instructor());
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
				instructor.getText(), Checks.amount(units.chosen()), day.chosen(), time.getText(), room.getText(), Checks.amount(fee.getText()),
				Checks.amount(slots.getText()), offered.isSelected(), 0);
	}
}
