package sers.ui.admin;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;

import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;

import sers.model.Settings;
import sers.model.Term;
import sers.service.RuleException;
import sers.service.SettingsService;
import sers.ui.look.Card;
import sers.ui.look.Choice;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.util.Checks;

/** The semester that is open for enrollment, and its dates. */
final class SettingsPage extends Page {

	private static final int WIDTH = 640;

	private final TextBox schoolYear = new TextBox("2026-2027"), opens = new TextBox("MM/dd/yyyy"), closes = new TextBox("MM/dd/yyyy"),
			dropUntil = new TextBox("MM/dd/yyyy"), mostUnits = new TextBox("");
	private final Choice<String> semester = new Choice<>(List.of(Term.FIRST, Term.SECOND), s -> s);
	private final Para problem = new Para("", WIDTH, Theme.strong(14), Theme.BAD);
	private List<String> saved = List.of();

	SettingsPage(AdminWindow window) {
		super(window);
		JPanel grid = new JPanel(new GridLayout(0, 2, 20, 18));
		grid.setOpaque(false);
		field(grid, "School year", schoolYear, "For example 2026-2027");
		field(grid, "Semester", semester, "Students can enroll for this one");
		field(grid, "Enrollment opens", opens, "Leave empty if it is already open");
		field(grid, "Enrollment closes", closes, "Leave empty for no last day");
		field(grid, "Last day to drop a course", dropUntil, "Leave empty for no last day");
		field(grid, "Most units for irregular students", mostUnits, "Regular students take their block's courses");
		problem.setVisible(false);
		JPanel buttons = Stack.across(10, new FlatButton("Save settings", Kind.MAIN, this::save));
		Stack.space(buttons);
		Card card = Card.down(18, Theme.heading("Enrollment"), grid, problem, buttons);

		JPanel row = new JPanel(new BorderLayout());
		row.setOpaque(false);
		row.add(card, BorderLayout.WEST);
		JPanel top = new JPanel(new BorderLayout());
		top.setOpaque(false);
		top.add(row, BorderLayout.NORTH);
		add(Scroll.down(top, Theme.GROUND));
	}

	private static void field(JPanel grid, String text, JComponent field, String hint) {
		JLabel label = Theme.label(text, Theme.strong(15), Theme.TEXT);
		label.setLabelFor(field);
		field.setPreferredSize(new Dimension(WIDTH / 2 - 10, Theme.CONTROL));
		grid.add(Stack.down(4, label, field, Theme.label(hint, Theme.text(13), Theme.MUTED)));
	}

	@Override
	void refresh() throws SQLException {
		Settings s = SettingsService.current();
		schoolYear.setText(s.term().schoolYear());
		semester.setSelectedItem(s.term().semester());
		opens.setText(Checks.text(s.opens()));
		closes.setText(Checks.text(s.closes()));
		dropUntil.setText(Checks.text(s.dropUntil()));
		mostUnits.setText(String.valueOf(s.maxUnits()));
		problem.setVisible(false);
		saved = typed();
	}

	private List<String> typed() {
		return List.of(schoolYear.getText().trim(), semester.chosen(), opens.getText().trim(), closes.getText().trim(),
				dropUntil.getText().trim(), mostUnits.getText().trim());
	}

	@Override
	boolean mayLeave() {
		return saved.isEmpty() || saved.equals(typed())
				|| Popup.confirm(window, "Leave without saving?", "The settings you changed are not saved yet.", "Leave without saving");
	}

	private void save() {
		window.attempt(() -> {
			try {
				SettingsService.save(schoolYear.getText(), semester.chosen(), opens.getText(), closes.getText(), dropUntil.getText(), mostUnits.getText());
			} catch (RuleException e) {
				problem.setText(e.getMessage());
				problem.setVisible(true);
				revalidate();
				return;
			}
			window.update();
			window.say("The settings are saved.", null);
		});
	}
}
