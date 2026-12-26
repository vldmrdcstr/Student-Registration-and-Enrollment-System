package sers.ui.admin;

import java.sql.SQLException;
import java.util.List;

import sers.model.DropRequest;
import sers.service.EnrollmentService;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.parts.ListPage;

/** Students who asked to drop a course. */
final class Drops extends ListPage<DropRequest> {

	Drops(AdminWindow window) {
		super(window, DropRequest::enrolledCourseID, "Search by student or course", "No drop requests are waiting",
				"When a student asks to drop a course, you decide here.", List.of());
		list.twoLines("Student", 22, r -> r.student().lastFirst(), r -> r.student().studentID())
				.twoLines("Course", 24, r -> r.course().name(), r -> r.course().code())
				.column("Reason", 30, DropRequest::reason);
	}

	@Override
	protected List<DropRequest> load() throws SQLException {
		return EnrollmentService.dropRequests();
	}

	@Override
	protected void describe(DropRequest r, Details to) {
		to.title(r.student().lastFirst(), r.student().studentID())
				.row("Course", r.course().code() + " " + r.course().name())
				.row("Year level", r.course().yearLevel()).row("Semester", r.course().semester())
				.row("Reason", r.reason())
				.note("If you approve, the course no longer counts in the student's fees.")
				.buttons(new FlatButton("Approve", Kind.MAIN, () -> decide(r, true)), new FlatButton("Refuse", Kind.DANGER, () -> decide(r, false)));
	}

	private void decide(DropRequest r, boolean approve) {
		String course = r.course().code() + " " + r.course().name();
		if (!Popup.confirm(window, approve ? "Drop this course?" : "Refuse this request?", approve
				? r.student().lastFirst() + " will no longer take " + course + ". This cannot be undone."
				: r.student().lastFirst() + " will stay in " + course + ".", approve ? "Drop the course" : "Refuse")) {
			return;
		}
		boolean done = window.attempt(() -> EnrollmentService.decideDrop(r, approve));
		window.update();
		if (done) {
			window.say(r.student().lastFirst() + (approve ? " dropped " : " stays in ") + course + ".", null);
		}
	}
}
