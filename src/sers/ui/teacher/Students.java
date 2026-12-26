package sers.ui.teacher;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Term;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.parts.ListPage;
import sers.util.Names;

/** Everybody in the teacher's classes. */
final class Students extends ListPage<Students.Member> {

	/** A student in one class. Somebody in two classes is on the list twice. */
	record Member(ClassList group, ClassMember student) {
	}

	private final TeacherWindow teacher;
	private final Choice<String> term, course;
	private final Map<String, String> names; // of the courses in the filter, by course ID
	private boolean filled;

	Students(TeacherWindow window) {
		this(window, new LinkedHashMap<>());
	}

	private Students(TeacherWindow window, Map<String, String> names) {
		this(window, names, filter("All semesters", List.of(), t -> t), filter("All my classes", List.of(), names::get));
	}

	private Students(TeacherWindow window, Map<String, String> names, Choice<String> term, Choice<String> course) {
		super(window, m -> m.student().enrolledCourseID(), "Search students", "You have no students yet",
				"They show up here once students are enrolled in your courses.", List.of(term, course));
		this.teacher = window;
		this.names = names;
		this.term = term;
		this.course = course;
		list.twoLines("Student", 26, m -> m.student().student().lastFirst(), m -> m.student().student().studentID())
				.twoLines("Class", 26, m -> m.group().course().name(), m -> name(m.group().course()))
				.twoLines("Year and block", 16, m -> Names.shortYear(m.student().yearLevel()), m -> block(m.student()))
				.column("Email", 24, m -> m.student().student().email()).wideOnly()
				.column("Grade", 15, m -> m.student().grade() == null && m.student().status().equals(EnrolledCourse.ACTIVE) ? "No grade" : grade(m.student()))
				.onOpen(() -> teacher.openGrades(list.selected().group()));
	}

	/** "PE101, IT", because programs share some codes. */
	private static String name(Course c) {
		return c.code() + ", " + Names.programCode(c.program());
	}

	private static String block(ClassMember m) {
		return m.block() == null || m.block().equals("N/A") ? "Irregular" : m.block();
	}

	private static String grade(ClassMember m) {
		return m.status().equals(EnrolledCourse.DROP_REQUEST) ? "Asked to drop" : m.grade() == null ? "No grade yet" : m.grade();
	}

	/** The filters only offer semesters and classes that exist. At first the newest semester is chosen. */
	@Override
	public void refresh() throws SQLException {
		List<String> terms = teacher.classes().stream().map(c -> c.term().toString()).distinct().toList();
		refill(term, terms);
		if (!filled && !terms.isEmpty()) {
			filled = true;
			term.setSelectedItem(terms.get(0)); // this reads the list again
			return;
		}
		String wanted = chosen(term);
		names.clear();
		for (ClassList c : teacher.classes()) {
			if (wanted == null || c.term().toString().equals(wanted)) {
				names.putIfAbsent(String.valueOf(c.course().id()), name(c.course()) + ": " + c.course().name());
			}
		}
		refill(course, List.copyOf(names.keySet()));
		super.refresh();
	}

	@Override
	protected List<Member> load() throws SQLException {
		String wantedTerm = chosen(term), wantedCourse = chosen(course);
		List<Member> members = new ArrayList<>();
		for (ClassList c : teacher.classes()) {
			if ((wantedTerm == null || c.term().toString().equals(wantedTerm))
					&& (wantedCourse == null || Objects.equals(String.valueOf(c.course().id()), wantedCourse))) {
				teacher.book().members(c.course().id(), c.term()).forEach(m -> members.add(new Member(c, m)));
			}
		}
		return members;
	}

	@Override
	protected void describe(Member m, Details to) {
		Course c = m.group().course();
		Term when = m.group().term();
		to.title(m.student().student().lastFirst(), m.student().student().studentID())
				.row("Program", Names.shortProgram(m.student().student().program())).row("Year level", Names.shortYear(m.student().yearLevel()))
				.row("Block", block(m.student())).row("Email", m.student().student().email());
		to.heading(c.name()).row("Course code", c.code()).row("Semester", when).row("Day", c.day()).row("Time", c.time()).row("Room", c.room())
				.row("Grade", grade(m.student()));
		to.buttons(new FlatButton("Enter grades of this class", Kind.MAIN, () -> teacher.openGrades(m.group())));
	}
}
