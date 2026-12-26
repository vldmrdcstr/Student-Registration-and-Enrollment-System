package sers.ui.admin;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.model.TermGrades;
import sers.service.EnrollmentService;
import sers.service.GradeService;
import sers.service.Reports;
import sers.service.RuleException;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.parts.GradeSlip;
import sers.ui.parts.ListPage;
import sers.ui.parts.SaveFile;
import sers.util.Names;

/** Students who are enrolled, and the courses they take. */
final class Enrolled extends ListPage<EnrollmentRow> {

	private final Choice<String> program, year, semester;

	Enrolled(AdminWindow window) {
		this(window, programs(), filter("All years", Names.YEAR_LEVELS, Names::shortYear), semesters());
	}

	private Enrolled(AdminWindow window, Choice<String> program, Choice<String> year, Choice<String> semester) {
		super(window, r -> r.enrollment().id(), "Search by name or student ID", "Nobody is enrolled yet",
				"Students show up here after you accept them.", List.of(program, year, semester));
		this.program = program;
		this.year = year;
		this.semester = semester;
		list.twoLines("Name", 24, r -> r.student().lastFirst(), r -> r.student().studentID())
				.column("Program", 9, r -> Names.programCode(r.enrollment().program()))
				.column("Year", 7, r -> year(r.enrollment().yearLevel()))
				.twoLines("Semester", 13, r -> r.enrollment().term().semester(), r -> r.enrollment().term().schoolYear())
				.column("Type", 10, r -> r.enrollment().type()).wideOnly()
				.column("Payment", 13, r -> payment(r.balance()))
				.onOpen(() -> FullForm.show(window, list.selected()));
		tool(new FlatButton("Save as Excel", Kind.PLAIN, this::save));
	}

	@Override
	protected List<EnrollmentRow> load() throws SQLException {
		return EnrollmentService.list(Enrollment.ENROLLED, new Filter(chosen(program), chosen(year), chosen(semester), null));
	}

	/** Saves what the list shows now, so the search and the filters choose who is in the file. */
	private void save() {
		List<EnrollmentRow> rows = list.shown();
		if (rows.isEmpty()) {
			Popup.tell(window, "Nobody to save", "There is nobody on this list.");
			return;
		}
		List<String> which = new ArrayList<>();
		for (Choice<String> filter : List.of(program, year, semester)) {
			if (chosen(filter) != null) {
				which.add(Names.shortYear(Names.shortProgram(chosen(filter))));
			}
		}
		if (!search.getText().isBlank()) {
			which.add("found with \"" + search.getText().trim() + "\"");
		}
		SaveFile.excel(window, "Enrolled students " + LocalDate.now(),
				Reports.enrolled(rows, which.isEmpty() ? "All programs, years and semesters" : String.join(", ", which)));
	}

	private void gradeSlip(EnrollmentRow r) {
		window.attempt(() -> {
			TermGrades grades = GradeService.history(r.student().id()).stream().filter(t -> t.enrollment().id() == r.enrollment().id())
					.findFirst().orElseThrow(() -> new RuleException(r.student().firstLast() + " is not enrolled any more. Press F5 to see the newest list."));
			GradeSlip.show(window, r.student(), grades);
		});
	}

	@Override
	protected void describe(EnrollmentRow r, Details to) {
		FullForm.student(r, to);
		FullForm.payment(r, to);
		to.link(new FlatButton("See the full application", Kind.LINK, () -> FullForm.show(window, r)));
		to.link(new FlatButton("Print grade slip", Kind.LINK, () -> gradeSlip(r)));
		window.attempt(() -> {
			List<EnrolledCourse> courses = EnrollmentService.courses(r.enrollment().id());
			to.heading("Courses");
			for (EnrolledCourse c : courses) {
				String state = c.grade() != null ? c.grade() + " (" + c.result() + ")" : c.status().equals(EnrolledCourse.ACTIVE) ? "" : c.status();
				to.row(c.course().code() + " " + c.course().name(), state.isEmpty() ? c.course().schedule() : state);
			}
		});
	}
}
