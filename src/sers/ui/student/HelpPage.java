package sers.ui.student;

import javax.swing.JPanel;

import sers.ui.look.Card;
import sers.ui.look.Para;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

/** Questions students often ask, and who to call. */
final class HelpPage extends Page {

	private static final String[][] QUESTIONS = {
			{ "What is this app for?", "It shows your schedule, courses, grades and fees. You can also print your certificate and grade slips, and enroll for the next semester." },
			{ "How can I update my contact information?", "Open My profile, change it, and press Save changes." },
			{ "Where can I find and pay my fees?", "Open Fees and press Pay now. You can pay everything at once or a part of it." },
			{ "How can I drop a course?", "Open Courses and grades and press Ask to drop next to the course. The registrar decides." },
			{ "When can I enroll for the next semester?", "When the school opens it, all your fees are paid, and all your grades are in. The button is on Home." },
			{ "What should I do if I forgot my password?", "Press Forgot password? on the sign-in window and type your student ID. We will email you a code to choose a new one." } };

	HelpPage(StudentWindow window) {
		super(window);
	}

	@Override
	public void refresh() {
		JPanel answers = Stack.down(18, Theme.heading("Frequently asked questions"));
		for (String[] q : QUESTIONS) {
			answers.add(Stack.down(3, new Para(q[0], 600, Theme.strong(15), Theme.TEXT), new Para(q[1], 600, Theme.text(15), Theme.MUTED)));
		}
		Card questions = Card.down(0, answers);
		questions.setMaximumSize(WIDEST);
		fill(questions, card("Call us", "(123) 456-7890\n(987) 654-3210\n(555) 123-4567"));
	}
}
