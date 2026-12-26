package sers.ui.admin;

import java.awt.CardLayout;
import java.sql.SQLException;
import java.util.List;

import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.service.EnrollmentService;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.parts.ListPage;
import sers.ui.parts.Page;
import sers.util.Names;

/** Irregular students who were accepted and still need courses: first the list, then one student's courses. */
final class Irregular extends Page {

	private final CardLayout cards = new CardLayout();
	private final Students students;
	private final Picker picker;
	private boolean picking;

	Irregular(AdminWindow window) {
		super(window);
		setLayout(cards);
		students = new Students(window, programs(), filter("All years", Names.YEAR_LEVELS, Names::shortYear), semesters());
		picker = new Picker(window, this::back);
		add(students, "list");
		add(picker, "courses");
	}

	private void choose(EnrollmentRow student) {
		if (student != null && window.attempt(() -> picker.open(student))) {
			picking = true;
			cards.show(this, "courses");
			picker.find();
		}
	}

	private void back() {
		picking = false;
		cards.show(this, "list");
		window.update();
	}

	@Override
	public void refresh() throws SQLException {
		students.refresh();
		if (picking) {
			picker.refresh();
		}
	}

	/** Leaving the page goes back to the list. Courses that were already added stay added. */
	@Override
	public boolean mayLeave() {
		picking = false;
		cards.show(this, "list");
		return true;
	}

	@Override
	public void fit(boolean compact) {
		students.fit(compact);
		picker.fit(compact);
	}

	@Override
	public void find() {
		(picking ? picker : students).find();
	}

	private final class Students extends ListPage<EnrollmentRow> {

		private final Choice<String> program, year, semester;

		Students(AdminWindow window, Choice<String> program, Choice<String> year, Choice<String> semester) {
			super(window, r -> r.enrollment().id(), "Search by name or student ID", "No irregular students are waiting",
					"Irregular students show up here after you accept them.", List.of(program, year, semester));
			this.program = program;
			this.year = year;
			this.semester = semester;
			list.twoLines("Name", 26, r -> r.student().lastFirst(), r -> r.student().studentID())
					.column("Program", 10, r -> Names.programCode(r.enrollment().program()))
					.column("Year", 8, r -> year(r.enrollment().yearLevel()))
					.twoLines("Semester", 14, r -> r.enrollment().term().semester(), r -> r.enrollment().term().schoolYear())
					.column("Payment", 13, r -> payment(r.balance()))
					.onOpen(() -> choose(list.selected()));
		}

		@Override
		protected List<EnrollmentRow> load() throws SQLException {
			return EnrollmentService.list(Enrollment.COURSE_PENDING, new Filter(chosen(program), chosen(year), chosen(semester), null));
		}

		@Override
		protected void describe(EnrollmentRow r, Details to) {
			FullForm.student(r, to);
			to.row("Paid", Names.money(r.balance().paid()));
			window.attempt(() -> {
				List<EnrolledCourse> courses = EnrollmentService.courses(r.enrollment().id());
				to.row("Courses chosen", courses.isEmpty() ? "None yet" : courses.size());
			});
			to.link(new FlatButton("See the full application", Kind.LINK, () -> FullForm.show(window, r)));
			to.buttons(new FlatButton("Choose courses", Kind.MAIN, () -> choose(r)));
		}
	}
}
