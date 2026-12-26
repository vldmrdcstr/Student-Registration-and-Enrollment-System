package sers.ui.apply;

import java.util.Map;

import sers.service.RegistrationService;
import sers.ui.look.Card;
import sers.ui.look.Field;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;

/** Step 2: parents or a guardian, and the previous school. */
final class FamilyStep extends Step {

	FamilyStep() {
		super("Family and school");
		String name = "Last name, first name, middle initial";
		add(Stack.down(20,
				Card.down(12, Theme.heading("Parents or guardian (at least one)"),
						Field.row(text("father", "Father", new TextBox(""), name), text("mother", "Mother (maiden name)", new TextBox(""), name)),
						Field.row(text("guardian", "Guardian", new TextBox(""), name),
								text("relationship", "Guardian's relationship to you", new TextBox(""), "For example aunt or uncle")),
						Field.row(text("parphone", "Phone of a parent or guardian", new TextBox(""), "For example 09123456789"), nothing())),
				Card.down(12, Theme.heading("Previous school"),
						Field.row(text("prevschool", "Name of the school", new TextBox(""), "Senior high school or college"),
								text("strand_prog", "Strand or program", new TextBox(""), "For example STEM")),
						text("schadd", "Address of the school", new TextBox(""), ""),
						Field.row(text("schemail", "Email of the school", new TextBox(""), ""),
								text("schphone", "Telephone of the school", new TextBox(""), "For example 043-123-4567")))));
	}

	@Override
	Map<String, String> check(Map<String, String> form) {
		return RegistrationService.checkFamilyAndSchool(form);
	}
}
