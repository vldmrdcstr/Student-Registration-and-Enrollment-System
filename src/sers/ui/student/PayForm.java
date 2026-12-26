package sers.ui.student;

import java.awt.Window;
import java.util.List;

import javax.swing.JPanel;
import javax.swing.SwingUtilities;

import sers.model.Balance;
import sers.service.PaymentService;
import sers.ui.look.Choice;
import sers.ui.look.Field;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.PasswordBox;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.util.Checks;

import static sers.util.Names.money;

/** A pretend payment: the card and account details are only checked for being filled in, and never saved. */
final class PayForm {

	private static final String CARD = "Credit/debit card", WALLET = "E-wallet";
	private static final int WIDTH = 460;

	private PayForm() {
	}

	static void show(StudentWindow window, Balance balance) {
		Choice<String> method = new Choice<>(List.of(CARD, WALLET), m -> m.equals(CARD) ? "Credit or debit card" : m);
		TextBox amount = new TextBox(""), number = new TextBox("#### #### #### ####"), name = new TextBox(""), expires = new TextBox("MM/yy"),
				account = new TextBox("#### #### #### ####");
		PasswordBox code = new PasswordBox();
		amount.setText(String.valueOf(balance.due()));
		JPanel card = Stack.down(8, Field.row(new Field("Card number", number, ""), new Field("Name on the card", name, "")),
				Field.row(new Field("Expiry date", expires, ""), new Field("Security code", code, "")));
		JPanel wallet = Stack.down(8, new Field("Account number", account, ""));
		wallet.setVisible(false);
		JPanel form = Stack.down(8, new Para(money(balance.due()) + " left to pay. You can also pay a part of it.", WIDTH, Theme.text(15), Theme.MUTED),
				Field.row(new Field("Pay with", method, ""), new Field("Amount (Php)", amount, "")), card, wallet);
		method.onChange(() -> {
			card.setVisible(method.chosen().equals(CARD));
			wallet.setVisible(method.chosen().equals(WALLET));
			Window popup = SwingUtilities.getWindowAncestor(form);
			if (popup != null) {
				popup.pack();
			}
		});
		int[] due = new int[1];
		boolean paid = Popup.ask(window, "Pay your fees", form, "Pay", Kind.MAIN, () -> {
			boolean empty = method.chosen().equals(CARD)
					? Checks.anyBlank(number.getText(), name.getText(), expires.getText()) || code.getPassword().length == 0
					: account.getText().isBlank();
			if (empty) {
				return "Please fill in every field.";
			}
			due[0] = PaymentService.pay(window.enrollment().id(), Checks.amount(amount.getText()), method.chosen());
			return null;
		});
		window.update();
		if (paid) {
			window.say("Your payment was successful. " + (due[0] > 0 ? "You still need to pay " + money(due[0]) + "." : "Your fees are fully paid."), null);
		}
	}
}
