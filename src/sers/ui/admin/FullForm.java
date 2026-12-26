package sers.ui.admin;

import java.awt.Dimension;
import java.util.Map;

import sers.model.Balance;
import sers.model.EnrollmentRow;
import sers.service.StudentService;
import sers.ui.look.Details;
import sers.ui.look.Popup;
import sers.ui.parts.ApplicantSummary;
import sers.ui.parts.MenuWindow;
import sers.util.Names;

/** Shows what a student wrote in the application form. */
final class FullForm {

	private FullForm() {
	}

	static void student(EnrollmentRow r, Details to) {
		to.title(r.student().lastFirst(), "BS " + Names.shortProgram(r.enrollment().program()));
		to.row("Student ID", r.student().studentID());
		to.row("Year level", Names.shortYear(r.enrollment().yearLevel()));
		to.row("Semester", r.enrollment().term());
		to.row("Type", r.enrollment().type());
		if (r.enrollment().isRegular()) {
			to.row("Block", r.enrollment().block());
		}
		to.row("Phone", r.student().phone());
		to.row("Email", r.student().email());
	}

	static void payment(EnrollmentRow r, Details to) {
		Balance b = r.balance();
		to.heading("Payment").row("To pay", Names.money(b.charges())).row("Paid", Names.money(b.paid()));
		if (b.refund() > 0) {
			to.row("To give back", Names.money(b.refund()));
		} else {
			to.row("Still to pay", Names.money(b.due()));
		}
	}

	static void show(MenuWindow window, EnrollmentRow r) {
		window.attempt(() -> {
			Map<String, String> a = StudentService.details(r.enrollment().id());
			Details form = new Details(560) {
				@Override
				public Dimension getPreferredSize() {
					return new Dimension(560, Math.min(560, window.getHeight() - 220));
				}
			};
			ApplicantSummary.fill(a, form.clear());
			Popup.read(window, "Application form", form);
		});
	}
}
