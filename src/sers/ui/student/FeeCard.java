package sers.ui.student;

import java.awt.Component;

import javax.swing.JPanel;

import sers.model.Balance;
import sers.model.Enrollment;
import sers.ui.look.Card;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

import static sers.util.Names.money;

/** What a student still has to pay for one semester, and the button to pay it. */
final class FeeCard {

	private FeeCard() {
	}

	/** On other pages than Fees, there is a second button that goes there. */
	static Card of(Page page, Balance balance, boolean history) {
		StudentWindow window = page.window;
		Enrollment enrollment = window.enrollment();
		boolean canPay = enrollment.isEnrolled() && balance.due() > 0;
		JPanel parts = Stack.down(12, Theme.heading("Fees"),
				Stack.down(2, Theme.label(headline(enrollment, balance), Theme.title(30), Theme.BROWN), page.para(text(enrollment, balance))));
		JPanel buttons = Stack.across(10);
		if (canPay) {
			buttons.add(new FlatButton("Pay now", Kind.GOLD, () -> PayForm.show(window, balance)), Stack.GROW);
		}
		if (history) {
			Component see = new FlatButton("See details", Kind.PLAIN, () -> window.go(StudentWindow.FEES));
			buttons.add(see, canPay ? null : Stack.GROW);
		}
		if (buttons.getComponentCount() > 0) {
			parts.add(buttons);
		}
		return Card.down(0, parts);
	}

	private static String headline(Enrollment enrollment, Balance balance) {
		if (paidAhead(enrollment, balance)) {
			return money(balance.paid());
		}
		if (balance.refund() > 0) {
			return money(balance.refund());
		}
		return enrollment.isRejected() ? "Nothing to pay" : balance.due() > 0 ? money(balance.due()) : "Fully paid";
	}

	/** Paid more than the miscellaneous fees, while the courses are not chosen yet. That is no refund. */
	private static boolean paidAhead(Enrollment enrollment, Balance balance) {
		return enrollment.isWaiting() && balance.refund() > 0;
	}

	private static String text(Enrollment enrollment, Balance balance) {
		if (paidAhead(enrollment, balance)) {
			return "paid so far. The fees of your courses are added once they are chosen.";
		}
		String paid = "You have paid " + money(balance.paid()) + " of " + money(balance.charges()) + ".";
		if (enrollment.isRejected()) {
			return balance.refund() > 0 ? "to give back to you. Please go to the cashier's office." : "You have not paid anything.";
		}
		if (balance.refund() > 0) {
			return "paid too much. Please go to the cashier's office to get it back.";
		}
		if (balance.due() == 0) {
			return paid;
		}
		if (enrollment.isWaiting()) {
			return (enrollment.isRegular() ? "left to pay" : "left to pay, without your courses") + ". You can pay after your enrollment is approved. "
					+ paid;
		}
		return "left to pay. " + paid;
	}
}
