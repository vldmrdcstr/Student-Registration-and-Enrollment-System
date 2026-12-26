package sers.ui.parts;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import sers.model.Balance;
import sers.model.Term;
import sers.ui.look.Choice;
import sers.util.Names;

/** One page of the administrator's or a teacher's window. */
public abstract class Page extends MenuPage {

	protected final MenuWindow window;

	protected Page(MenuWindow window) {
		this.window = window;
	}

	// ---- Small helpers for every page ----

	/** A filter whose first item means "everything". */
	protected static Choice<String> filter(String all, List<String> items, Function<String, String> text) {
		List<String> choices = new ArrayList<>(List.of(""));
		choices.addAll(items);
		Choice<String> filter = new Choice<>(choices, item -> item.isEmpty() ? all : text.apply(item));
		filter.getAccessibleContext().setAccessibleName(all);
		return filter;
	}

	public static Choice<String> programs() {
		return filter("All programs", Names.PROGRAMS, Names::shortProgram);
	}

	public static Choice<String> semesters() {
		return filter("Both semesters", List.of(Term.FIRST, Term.SECOND), s -> s);
	}

	/** Null means everything, which is what the services expect. */
	public static String chosen(Choice<String> filter) {
		return filter.getSelectedIndex() > 0 ? filter.chosen() : null;
	}

	/** "1st", for narrow columns. */
	protected static String year(String yearLevel) {
		return yearLevel.split(" ")[0];
	}

	/** "Paid", "Partly paid", "Not paid" or "Overpaid" */
	protected static String payment(Balance balance) {
		return balance.refund() > 0 ? "Overpaid" : balance.status();
	}
}
