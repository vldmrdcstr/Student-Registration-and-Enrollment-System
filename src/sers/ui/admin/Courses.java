package sers.ui.admin;

import java.awt.Dimension;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;
import javax.swing.JScrollPane;

import sers.model.Course;
import sers.model.Filter;
import sers.service.CourseService;
import sers.service.PrerequisiteService;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.ui.parts.ListPage;
import sers.util.Names;

/** Every course: its schedule, seats and prerequisites. */
final class Courses extends ListPage<Course> {

	static final List<String> YEARS = Names.YEAR_LEVELS.stream().map(Names::shortYear).toList();

	private final Choice<String> program, year, semester;
	private Map<String, Map<String, List<String>>> needs = Map.of();

	Courses(AdminWindow window) {
		this(window, programs(), filter("All years", YEARS, y -> y), semesters());
	}

	private Courses(AdminWindow window, Choice<String> program, Choice<String> year, Choice<String> semester) {
		super(window, Course::id, "Search courses", "There are no courses yet", "Add the first one with the button above.",
				List.of(program, year, semester));
		this.program = program;
		this.year = year;
		this.semester = semester;
		tool(new FlatButton("Add a course", Kind.MAIN, () -> edit(null)));
		list.twoLines("Course", 25, Course::name, c -> c.code() + ", " + Names.programCode(c.program()))
				.twoLines("Offered in", 15, Course::yearLevel, Course::semester)
				.twoLines("Schedule", 21, Course::day, Course::time)
				.column("Instructor", 15, Course::instructor).wideOnly()
				.column("Seats", 10, Course::seats)
				.column("Open", 8, c -> c.offered() ? "Yes" : "No")
				.onOpen(() -> edit(list.selected()));
	}

	@Override
	protected List<Course> load() throws SQLException {
		needs = PrerequisiteService.all();
		return CourseService.list(new Filter(chosen(program), chosen(year), chosen(semester), null));
	}

	private List<String> needs(Course c) {
		return needs.getOrDefault(c.program(), Map.of()).getOrDefault(c.code(), List.of());
	}

	@Override
	protected void describe(Course c, Details to) {
		List<String> before = needs(c);
		to.title(c.name(), c.code()).row("Program", Names.shortProgram(c.program())).row("Offered in", c.yearLevel() + ", " + c.semester())
				.row("Instructor", c.instructor())
				.row("Teacher account", c.teacherID() == null ? "No" : "Yes").row("Day", c.day()).row("Time", c.time()).row("Room", c.room())
				.row("Units", c.units()).row("Fee", Names.money(c.fee())).row("Seats taken", c.taken() + " of " + c.slots())
				.row("Open to students", c.offered() ? "Yes" : "No")
				.row("Must pass first", before.isEmpty() ? "Nothing" : String.join(", ", before));
		to.buttons(new FlatButton("Edit", Kind.MAIN, () -> edit(c)), new FlatButton("Prerequisites", Kind.PLAIN, () -> prerequisites(c)));
	}

	/** Null means a new course. */
	private void edit(Course course) {
		Course saved = CourseForm.show(window, course);
		if (saved != null) {
			window.update();
			window.say(saved.code() + " " + saved.name() + (course == null ? " was added." : " was changed."), null);
		}
	}

	private void prerequisites(Course course) {
		window.attempt(() -> {
			List<Course> candidates = PrerequisiteService.candidates(course);
			if (candidates.isEmpty()) {
				Popup.tell(window, "Prerequisites", course.code() + " is offered in the first semester of the program, "
						+ "so no course can come before it.");
				return;
			}
			List<TickBox> boxes = new ArrayList<>();
			JPanel rows = Stack.down(4);
			for (Course candidate : candidates) {
				TickBox box = new TickBox(candidate.code() + "  " + candidate.name() + "  (" + candidate.yearLevel() + ")",
						needs(course).contains(candidate.code()));
				box.setActionCommand(candidate.code());
				boxes.add(box);
				rows.add(box);
			}
			JScrollPane scroll = Scroll.of(rows);
			scroll.setPreferredSize(new Dimension(520, Math.min(340, rows.getPreferredSize().height + 4)));
			boolean saved = Popup.ask(window, "Prerequisites", Stack.down(12,
					Theme.label("Students must pass these before " + course.code() + " " + course.name() + ":"), scroll), "Save", Kind.MAIN, () -> {
						PrerequisiteService.save(course, boxes.stream().filter(TickBox::isSelected).map(TickBox::getActionCommand).toList());
						return null;
					});
			if (saved) {
				window.update();
				window.say("The prerequisites of " + course.code() + " are saved.", null);
			}
		});
	}
}
