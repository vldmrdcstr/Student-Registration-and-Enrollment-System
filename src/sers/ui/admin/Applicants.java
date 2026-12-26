package sers.ui.admin;

import java.sql.SQLException;
import java.util.List;

import sers.model.Enrollment;
import sers.model.EnrollmentRow;
import sers.model.Filter;
import sers.service.EnrollmentService;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.parts.ListPage;
import sers.util.Names;

/** New and returning students who wait to be accepted or rejected. */
final class Applicants extends ListPage<EnrollmentRow> {

	private final Choice<String> program, year, semester, type;

	Applicants(AdminWindow window) {
		this(window, programs(), filter("All years", Names.YEAR_LEVELS, Names::shortYear), semesters(),
				filter("All types", List.of(Enrollment.REGULAR, Enrollment.IRREGULAR), t -> t));
	}

	private Applicants(AdminWindow window, Choice<String> program, Choice<String> year, Choice<String> semester, Choice<String> type) {
		super(window, r -> r.enrollment().id(), "Search by name", "No applicants are waiting", "New applications will show up here.",
				List.of(program, year, semester, type));
		this.program = program;
		this.year = year;
		this.semester = semester;
		this.type = type;
		list.column("Name", 28, r -> r.student().lastFirst())
				.column("Program", 10, r -> Names.programCode(r.enrollment().program()))
				.column("Year", 7, r -> year(r.enrollment().yearLevel()))
				.column("Type", 10, r -> r.enrollment().type())
				.column("Student", 11, r -> r.returning() ? "Returning" : "New").wideOnly()
				.column("Payment", 14, r -> payment(r.balance()))
				.onOpen(() -> FullForm.show(window, list.selected()));
	}

	@Override
	protected List<EnrollmentRow> load() throws SQLException {
		return EnrollmentService.list(Enrollment.PENDING, new Filter(chosen(program), chosen(year), chosen(semester), chosen(type)));
	}

	@Override
	protected void describe(EnrollmentRow r, Details to) {
		FullForm.student(r, to);
		FullForm.payment(r, to);
		to.link(new FlatButton("See the full application", Kind.LINK, () -> FullForm.show(window, r)));
		to.buttons(new FlatButton("Accept", Kind.MAIN, () -> accept(r)), new FlatButton("Reject", Kind.DANGER, () -> reject(r)));
	}

	private void accept(EnrollmentRow r) {
		boolean done = window.attempt(() -> EnrollmentService.accept(r.enrollment().id()));
		window.update();
		if (done) {
			window.say(r.student().lastFirst() + " was accepted." + (r.enrollment().isRegular() ? ""
					: " Next, choose their courses under Irregular students."), () -> undo(r));
		}
	}

	private void reject(EnrollmentRow r) {
		TextBox reason = new TextBox("");
		reason.getAccessibleContext().setAccessibleName("Reason");
		boolean done = Popup.ask(window, "Reject " + r.student().lastFirst() + "?", Stack.down(6,
				Theme.label("Reason (you can leave this empty)", Theme.strong(15), Theme.TEXT), reason,
				Theme.label("The student will see it.", Theme.text(14), Theme.MUTED)), "Reject", Kind.DANGER, () -> {
					EnrollmentService.reject(r.enrollment().id(), reason.getText());
					return null;
				});
		window.update();
		if (done) {
			window.say(r.student().lastFirst() + " was rejected.", () -> undo(r));
		}
	}

	private void undo(EnrollmentRow r) {
		boolean done = window.attempt(() -> EnrollmentService.undoDecision(r.enrollment().id()));
		window.update();
		if (done) {
			window.say(r.student().lastFirst() + " is waiting for your decision again.", null);
		}
	}
}
