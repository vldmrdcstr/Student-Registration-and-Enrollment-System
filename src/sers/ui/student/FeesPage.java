package sers.ui.student;

import java.sql.SQLException;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import javax.swing.JPanel;

import sers.model.Balance;
import sers.model.EnrolledCourse;
import sers.model.Payment;
import sers.service.EnrollmentService;
import sers.service.PaymentService;
import sers.ui.look.Card;
import sers.ui.look.Para;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

import static sers.util.Names.money;

/** What one semester costs, and every payment the student made. */
final class FeesPage extends Page {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
			TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);

	FeesPage(StudentWindow window) {
		super(window);
	}

	@Override
	public void refresh() throws SQLException {
		Balance balance = PaymentService.balance(window.enrollment().id());
		if (window.enrollment().isRejected()) { // a rejected application costs nothing
			fill(payments(), FeeCard.of(this, balance, false));
			return;
		}
		JPanel main = Stack.down(20, courses(balance), payments());
		fill(main, FeeCard.of(this, balance, false), card("Paying with cash?", "Go to the cashier's office: Window 6, in the lobby on the ground floor."));
	}

	private Card courses(Balance balance) throws SQLException {
		PlainTable table = new PlainTable().column("Course", 50).number("Units", 10).number("Fee (Php)", 16);
		for (EnrolledCourse c : EnrollmentService.courses(window.enrollment().id())) {
			if (!c.isDropped()) {
				table.row(new TwoLines(c.course().name(), c.course().code()), c.course().units(), number(c.fee()));
			}
		}
		table.row("Miscellaneous fees", null, number(PaymentService.MISCELLANEOUS));
		return table.total("Total", null, number(balance.charges())).inCard("Fees for the " + window.enrollment().term());
	}

	private Card payments() throws SQLException {
		List<Payment> payments = PaymentService.history(window.student().id());
		if (payments.isEmpty()) {
			return Card.down(4, Theme.heading("Your payments"), new Para("No payments yet.", 500, Theme.text(15), Theme.MUTED));
		}
		PlainTable table = new PlainTable().column("Date", 22).column("Semester", 26).column("Payment", 26).number("Amount (Php)", 16);
		for (Payment p : payments) {
			table.row(p.paidOn() == null ? "Not recorded" : new TwoLines(DATE.format(p.paidOn()), TIME.format(p.paidOn())),
					new TwoLines(p.term().semester(), p.term().schoolYear()), p.method(), number(p.amount()));
		}
		return table.inCard("Your payments");
	}

	/** The column already says that it is pesos. */
	private static String number(int amount) {
		return money(amount).replace("Php ", "");
	}
}
