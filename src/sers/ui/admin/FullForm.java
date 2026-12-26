package sers.ui.admin;

import java.awt.Dimension;
import java.util.Map;

import sers.model.Balance;
import sers.model.EnrollmentRow;
import sers.service.StudentService;
import sers.ui.look.Details;
import sers.ui.look.Popup;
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
		to.heading("Payment").row("To pay", Page.money(b.charges())).row("Paid", Page.money(b.paid()));
		if (b.refund() > 0) {
			to.row("To give back", Page.money(b.refund()));
		} else {
			to.row("Still to pay", Page.money(b.due()));
		}
	}

	static void show(AdminWindow window, EnrollmentRow r) {
		window.attempt(() -> {
			Map<String, String> a = StudentService.details(r.enrollment().id());
			Details form = new Details(560) {
				@Override
				public Dimension getPreferredSize() {
					return new Dimension(560, Math.min(560, window.getHeight() - 220));
				}
			};
			form.clear().title(Names.lastFirst(a.get("lname"), a.get("fname"), a.get("mname")), a.get("program"))
					.row("Date of birth", a.get("dob")).row("Age", a.get("age")).row("Gender", a.get("gender"))
					.row("Nationality", a.get("nationality")).row("Permanent address", a.get("permadd"))
					.row("Current address", a.get("curradd")).row("Email", a.get("email")).row("Phone", a.get("phone"))
					.heading("Parents or guardian").row("Father", a.get("father")).row("Mother", a.get("mother"))
					.row("Guardian", a.get("guardian")).row("Relationship to student", a.get("relationship")).row("Phone", a.get("parphone"))
					.heading("Previous school").row("School", a.get("prevschool")).row("Strand or program", a.get("strand_prog"))
					.row("Address", a.get("schadd")).row("Email", a.get("schemail")).row("Telephone", a.get("schphone"))
					.heading("Enrollment").row("Year level", a.get("yearlvl")).row("Semester", a.get("semester") + ", " + a.get("schoolyear"))
					.row("Type", a.get("type")).row("Block", a.get("block"));
			Popup.read(window, "Application form", form);
		});
	}
}
