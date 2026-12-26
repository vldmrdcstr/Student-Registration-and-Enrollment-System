package sers.ui.student;

import java.util.List;

import javax.swing.JPanel;

import sers.model.Enrollment;
import sers.model.NextTerm;
import sers.service.EnrollmentService;
import sers.ui.look.Choice;
import sers.ui.look.Field;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.util.Names;

/** Lets a returning student choose their type and block for the new semester. */
final class EnrollForm {

	private static final int WIDTH = 420;

	private EnrollForm() {
	}

	static void show(StudentWindow window) {
		window.attempt(() -> {
			NextTerm next = EnrollmentService.nextTerm(window.student().id());
			boolean canBeRegular = next.whyIrregular() == null;
			Choice<String> type = new Choice<>(canBeRegular ? List.of(Enrollment.REGULAR, Enrollment.IRREGULAR) : List.of(Enrollment.IRREGULAR), t -> t);
			type.setSelectedItem(next.type());
			Choice<String> block = new Choice<>(Names.blocks(next.program(), next.yearLevel()), b -> b);
			Field blockField = new Field("Block", block, "");
			blockField.setVisible(Enrollment.REGULAR.equals(type.chosen()));
			type.onChange(() -> blockField.setVisible(Enrollment.REGULAR.equals(type.chosen())));
			JPanel form = Stack.down(14,
					new Para("BS " + Names.shortProgram(next.program()) + ", " + Names.shortYear(next.yearLevel()), WIDTH, Theme.text(15), Theme.MUTED),
					Field.row(new Field("Type", type, ""), blockField),
					new Para(canBeRegular ? "Regular students take the courses of their block. Irregular students choose their courses with the registrar."
							: "You can only enroll as Irregular. " + next.whyIrregular() + " The registrar will choose your courses with you.", WIDTH,
							Theme.text(14), Theme.MUTED));
			boolean sent = Popup.ask(window, "Enroll for the " + next.term(), form, "Send", Kind.MAIN, () -> {
				EnrollmentService.enrollAgain(window.student().id(), type.chosen(), block.chosen());
				return null;
			});
			if (sent) {
				window.showNewest();
				window.go(StudentWindow.HOME);
				window.say("Your enrollment was sent. Please wait for it to be approved.", null);
			}
		});
	}
}
