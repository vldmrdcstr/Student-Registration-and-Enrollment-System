package sers.ui.apply;



import sers.model.Login;
import sers.ui.look.Card;
import sers.ui.look.CopyText;
import sers.ui.look.Para;
import sers.ui.look.Theme;

/** The end: how the student can sign in. */
final class DoneStep extends Step {

	DoneStep() {
		super("Done");
	}

	/** The password is not stored anywhere readable. If it could not be emailed, this is the only chance to write it down. */
	void show(Login login, String email, boolean emailed) {
		removeAll();
		Para next = new Para("The registrar will check your application. Sign in to see when it is approved.", 600, Theme.text(15), Theme.MUTED);
		if (emailed) {
			add(Card.down(8, Theme.heading("Your application was sent"),
					new Para("We sent your student ID and password to " + email + ".", 600, Theme.text(15), Theme.TEXT), next));
		} else {
			add(Card.down(8, Theme.heading("Your application was sent"),
					new Para("Please write down your login now. The password is only shown once.", 600, Theme.strong(15), Theme.BAD),
					Theme.label("Student ID", Theme.text(14), Theme.MUTED), new CopyText(login.username()),
					Theme.label("Password", Theme.text(14), Theme.MUTED), new CopyText(login.password()), next));
		}
	}

	@Override
	String button() {
		return "Go to sign in";
	}
}
