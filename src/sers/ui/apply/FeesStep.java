package sers.ui.apply;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import sers.model.Course;
import sers.model.Enrollment;
import sers.model.Term;
import sers.service.PaymentService;
import sers.service.RegistrationService;
import sers.service.RuleException;
import sers.ui.look.Card;
import sers.ui.look.Field;
import sers.ui.look.Para;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.util.Checks;

import static sers.util.Names.money;

/** Step 5: what the semester costs, and an optional first payment. */
final class FeesStep extends Step {

	private final Term term;
	private final JPanel fees = Stack.down(0);
	private final TickBox payNow = new TickBox("I want to pay a part of it now", false);
	private final TextBox amount = new TextBox("");
	private final Field amountField = new Field("Amount (Php)", amount, "At least " + money(PaymentService.MIN_INITIAL_PAYMENT));
	private int total;

	FeesStep(Term term) {
		super("Fees");
		this.term = term;
		amountField.setVisible(false);
		payNow.addActionListener(e -> {
			amountField.setVisible(payNow.isSelected());
			amountField.wrong(null);
			if (payNow.isSelected()) {
				amount.requestFocusInWindow();
			}
			revalidate();
		});
		add(Stack.down(20, fees, Card.down(12, Theme.heading("First payment"),
				new Para("You can also pay later, after your application is approved.", 600, Theme.text(15), Theme.MUTED), payNow,
				Field.row(amountField, nothing(), nothing()))));
	}

	@Override
	void open(Map<String, String> form) throws SQLException {
		boolean regular = form.get("type").equals(Enrollment.REGULAR);
		List<Course> courses = regular ? RegistrationService.regularCourses(form.get("program"), form.get("yearlvl"), term) : List.of();
		PlainTable table = new PlainTable().column("Course", 50).number("Units", 10).number("Fee (Php)", 16);
		for (Course c : courses) {
			table.row(new TwoLines(c.name(), c.code()), c.units(), number(c.fee()));
		}
		table.row("Miscellaneous fees", null, number(PaymentService.MISCELLANEOUS));
		total = PaymentService.MISCELLANEOUS + courses.stream().mapToInt(Course::fee).sum();
		table.total(regular ? "Total" : "Total without your courses", null, number(total));
		fees.removeAll();
		fees.add(table.inCard("Fees for the " + term));
		if (!regular) {
			fees.add(new Para("The registrar will choose your courses with you after you are accepted. Their fees are added then.", 600,
					Theme.text(14), Theme.MUTED));
		}
		revalidate();
	}

	private static String number(int amount) {
		return money(amount).replace("Php ", "");
	}

	/** The first payment, or 0. Refuses an amount that is too small or too big. */
	int payment(String type) {
		if (!payNow.isSelected()) {
			return 0;
		}
		int typed = Checks.amount(amount.getText());
		try {
			PaymentService.checkInitialPayment(typed, type, total);
		} catch (RuleException e) {
			amountField.wrong(e.getMessage());
			amountField.focus();
			throw e;
		}
		return typed;
	}

	@Override
	String button() {
		return "Send application";
	}
}
