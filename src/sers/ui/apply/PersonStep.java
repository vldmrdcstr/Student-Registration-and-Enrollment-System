package sers.ui.apply;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import sers.service.RegistrationService;
import sers.ui.look.Card;
import sers.ui.look.Choice;
import sers.ui.look.Field;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.TickBox;
import sers.util.Checks;

/** Step 1: who is applying. */
final class PersonStep extends Step {

	private final TextBox born = new TextBox("MM/dd/yyyy"), permanent = new TextBox(""), current = new TextBox("");
	private final Choice<String> gender = choose(List.of("Male", "Female"), g -> g);
	private final TickBox same = new TickBox("I live at my permanent address", false);

	PersonStep() {
		super("About you");
		add(Stack.down(20,
				Card.down(12, Theme.heading("Your name"), Field.row(text("fname", "First name", new TextBox(""), ""),
						text("mname", "Middle name", new TextBox(""), "Leave empty if you have none"), text("lname", "Last name", new TextBox(""), ""))),
				Card.down(12, Theme.heading("About you"), Field.row(text("dob", "Date of birth", born, "For example 02/28/2006"),
						choice("gender", "Gender", gender, ""), text("nationality", "Nationality", new TextBox(""), ""))),
				Card.down(12, Theme.heading("How we can reach you"),
						Field.row(text("email", "Email", new TextBox(""), "We send your student ID and password here"),
								text("phone", "Phone", new TextBox(""), "For example 09123456789")),
						text("permadd", "Permanent address", permanent, ""), same, text("curradd", "Current address", current, ""))));
		same.addActionListener(e -> copyAddress());
		permanent.onChange(this::copyAddress);
	}

	private void copyAddress() {
		current.setEnabled(!same.isSelected());
		if (same.isSelected()) {
			current.setText(permanent.getText());
		}
	}

	@Override
	void read(Map<String, String> form) {
		super.read(form);
		int age = Checks.age(born.getText());
		form.put("age", age < 0 ? "" : String.valueOf(age));
	}

	@Override
	Map<String, String> check(Map<String, String> form) {
		return RegistrationService.checkPerson(form);
	}

	@Override
	void finish(Map<String, String> form) throws SQLException {
		RegistrationService.checkIsNew(form.get("fname"), form.get("lname"), form.get("dob"), form.get("email"));
	}
}
