package sers.ui.admin;

import java.sql.SQLException;
import java.util.List;

import sers.model.Enrollment;
import sers.model.Refund;
import sers.service.PaymentService;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.parts.ListPage;
import sers.util.Names;

/** Students who paid more than they owe. */
final class Refunds extends ListPage<Refund> {

	Refunds(AdminWindow window) {
		super(window, Refund::enrollmentID, "Search by name or student ID", "No refunds to give back",
				"Students show up here when they paid too much, or paid and were rejected.", List.of());
		list.twoLines("Student", 26, r -> r.student().lastFirst(), r -> r.student().studentID())
				.twoLines("Semester", 14, r -> r.term().semester(), r -> r.term().schoolYear())
				.column("Reason", 13, Refunds::reason)
				.number("Amount (Php)", 16, Refund::amount);
	}

	private static String reason(Refund r) {
		return r.status().equals(Enrollment.REJECTED) ? "Rejected" : "Overpaid";
	}

	@Override
	protected List<Refund> load() throws SQLException {
		return PaymentService.refunds();
	}

	@Override
	protected void describe(Refund r, Details to) {
		to.title(r.student().lastFirst(), r.student().studentID())
				.row("To give back", Names.money(r.amount())).row("Reason", reason(r)).row("Semester", r.term())
				.row("Phone", r.student().phone()).row("Email", r.student().email())
				.note("Press the button after the cashier gave the money back.")
				.buttons(new FlatButton("Record the refund", Kind.MAIN, () -> record(r)));
	}

	private void record(Refund r) {
		if (!Popup.confirm(window, "Record this refund?", "Was " + Names.money(r.amount()) + " given back to " + r.student().lastFirst()
				+ "? This cannot be undone.", "Yes, it was given back")) {
			return;
		}
		boolean done = window.attempt(() -> PaymentService.refund(r));
		window.update();
		if (done) {
			window.say("The refund of " + Names.money(r.amount()) + " to " + r.student().lastFirst() + " is recorded.", null);
		}
	}
}
