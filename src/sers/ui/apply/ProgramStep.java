package sers.ui.apply;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import sers.model.Enrollment;
import sers.model.Term;
import sers.service.RegistrationService;
import sers.ui.look.Card;
import sers.ui.look.Choice;
import sers.ui.look.Field;
import sers.ui.look.Para;
import sers.ui.look.Theme;
import sers.util.Names;

/** Step 3: what the applicant wants to study. */
final class ProgramStep extends Step {

	private final Term term;
	private final Choice<String> program = choose(Names.PROGRAMS, Names::shortProgram), year = choose(Names.YEAR_LEVELS, y -> y),
			type = choose(List.of(Enrollment.REGULAR, Enrollment.IRREGULAR), t -> t), block = choose(List.of(), b -> b);
	private final Field blockField;

	ProgramStep(Term term) {
		super("Program");
		this.term = term;
		blockField = choice("block", "Block", block, "Your class group");
		add(Card.down(12, Theme.heading("What do you want to study?"),
				new Para("You are applying for the " + term + ".", 600, Theme.text(15), Theme.MUTED),
				Field.row(choice("program", "Program", program, "Bachelor of Science"), choice("yearlvl", "Year level", year, "")),
				Field.row(choice("type", "Type", type, ""), blockField),
				new Para("Regular students take the courses of their block. Irregular students choose their courses with the registrar after they are accepted.",
						600, Theme.text(14), Theme.MUTED)));
		for (Choice<String> choice : List.of(program, year, type)) {
			choice.onChange(this::updateBlocks);
		}
		updateBlocks();
	}

	private void updateBlocks() {
		blockField.setVisible(!Enrollment.IRREGULAR.equals(type.chosen()));
		String before = block.chosen();
		block.removeAllItems();
		block.addItem("");
		Names.blocks(program.chosen(), year.chosen()).forEach(block::addItem);
		block.setSelectedItem(before);
		if (block.getSelectedIndex() < 0) {
			block.setSelectedIndex(0);
		}
	}

	@Override
	void read(Map<String, String> form) {
		super.read(form);
		if (Enrollment.IRREGULAR.equals(type.chosen())) {
			form.put("block", "N/A");
		}
		form.put("semester", term.semester());
		form.put("schoolyear", term.schoolYear());
	}

	@Override
	Map<String, String> check(Map<String, String> form) {
		return RegistrationService.checkProgram(form);
	}

	@Override
	void finish(Map<String, String> form) throws SQLException {
		if (form.get("type").equals(Enrollment.REGULAR)) {
			RegistrationService.regularCourses(form.get("program"), form.get("yearlvl"), term);
		}
	}
}
