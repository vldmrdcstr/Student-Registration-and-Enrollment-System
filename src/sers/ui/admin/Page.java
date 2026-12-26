package sers.ui.admin;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Function;

import javax.swing.JPanel;

import sers.model.Balance;
import sers.model.Term;
import sers.ui.look.Choice;
import sers.util.Names;

/** One page of the administrator's window. */
abstract class Page extends JPanel {

	final AdminWindow window;

	Page(AdminWindow window) {
		super(new BorderLayout(20, 20));
		this.window = window;
		setOpaque(false);
	}

	/** Reads everything from the database again. Runs every time the page is opened. */
	abstract void refresh() throws SQLException;

	/** Asks before something that is not saved gets lost. */
	boolean mayLeave() {
		return true;
	}

	/** Called when the window becomes small or big. */
	void fit(boolean compact) {
	}

	/** Puts the cursor in the page's search box, if it has one. */
	void find() {
	}

	// ---- Small helpers for every page ----

	/** A filter whose first item means "everything". */
	static Choice<String> filter(String all, List<String> items, Function<String, String> text) {
		List<String> choices = new ArrayList<>(List.of(""));
		choices.addAll(items);
		Choice<String> filter = new Choice<>(choices, item -> item.isEmpty() ? all : text.apply(item));
		filter.getAccessibleContext().setAccessibleName(all);
		return filter;
	}

	static Choice<String> programs() {
		return filter("All programs", Names.PROGRAMS, Names::shortProgram);
	}

	static Choice<String> semesters() {
		return filter("Both semesters", List.of(Term.FIRST, Term.SECOND), s -> s);
	}

	/** Null means everything, which is what the services expect. */
	static String chosen(Choice<String> filter) {
		return filter.getSelectedIndex() > 0 ? filter.chosen() : null;
	}

	/** "1st", for narrow columns. */
	static String year(String yearLevel) {
		return yearLevel.split(" ")[0];
	}

	static String money(int amount) {
		return String.format(Locale.ENGLISH, "Php %,d", amount);
	}

	/** "Paid", "Partly paid", "Not paid" or "Overpaid" */
	static String payment(Balance balance) {
		return balance.refund() > 0 ? "Overpaid" : balance.status();
	}

	static String count(int number, String one, String many) {
		return number + " " + (number == 1 ? one : many);
	}
}
