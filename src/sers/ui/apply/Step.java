package sers.ui.apply;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

import javax.swing.JComponent;
import javax.swing.JPanel;

import sers.ui.look.Choice;
import sers.ui.look.Field;
import sers.ui.look.Input;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;

/** One step of the application form. Its fields are kept by the column names of the applicants table. */
abstract class Step extends JPanel {

	final String name;
	private final Map<String, Field> fields = new LinkedHashMap<>();
	private final Map<String, Supplier<String>> typed = new LinkedHashMap<>();

	Step(String name) {
		super(new BorderLayout());
		this.name = name;
		setOpaque(false);
	}

	final Field text(String column, String label, TextBox box, String hint) {
		typed.put(column, () -> box.getText().trim());
		return add(column, label, box, hint);
	}

	/** Nothing is chosen at first, so nobody sends an answer they did not think about. */
	final Field choice(String column, String label, Choice<String> choice, String hint) {
		typed.put(column, choice::chosen);
		return add(column, label, choice, hint);
	}

	static Choice<String> choose(List<String> items, Function<String, String> text) {
		List<String> all = new ArrayList<>(List.of(""));
		all.addAll(items);
		return new Choice<>(all, item -> item.isEmpty() ? "Choose" : text.apply(item));
	}

	private Field add(String column, String label, Input input, String hint) {
		Field field = new Field(label, input, hint);
		fields.put(column, field);
		return field;
	}

	/** An empty place in a row of fields. */
	static JComponent nothing() {
		return Stack.across(0);
	}

	/** Runs every time the step is shown, with everything typed so far. */
	void open(Map<String, String> form) throws SQLException {
	}

	/** Adds what was typed here to the form. */
	void read(Map<String, String> form) {
		typed.forEach((column, value) -> form.put(column, value.get() == null ? "" : value.get()));
	}

	/** What is wrong in this step, by column name. */
	Map<String, String> check(Map<String, String> form) {
		return Map.of();
	}

	/** A last check that needs the database. Refuses with a RuleException. */
	void finish(Map<String, String> form) throws SQLException {
	}

	/** Shows each problem below its field, and goes to the first one. */
	final void mark(Map<String, String> problems) {
		fields.forEach((column, field) -> field.wrong(problems.get(column)));
		problems.keySet().stream().filter(fields::containsKey).findFirst().ifPresent(column -> fields.get(column).focus());
	}

	/** Puts the cursor in the first field, if there is one. */
	final void start() {
		fields.values().stream().findFirst().ifPresent(Field::focus);
	}

	/** The button that goes on from here. */
	String button() {
		return "Continue";
	}
}
