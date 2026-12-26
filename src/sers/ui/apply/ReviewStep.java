package sers.ui.apply;

import java.util.Map;

import sers.ui.look.Card;
import sers.ui.look.Details;
import sers.ui.look.Para;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.parts.ApplicantSummary;

/** Step 4: everything the applicant typed. */
final class ReviewStep extends Step {

	private final Details details = new Details(ApplyWindow.WIDTH) {
		@Override
		protected boolean scrolls() {
			return false; // the whole step does
		}
	};

	ReviewStep() {
		super("Review");
		add(Stack.down(20, Card.down(4, Theme.heading("Is everything correct?"),
				new Para("Please read it once more. To change something, press its step on the left.", 600, Theme.text(15), Theme.MUTED)), details));
	}

	@Override
	void open(Map<String, String> form) {
		ApplicantSummary.fill(form, details.clear());
	}
}
