package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.sql.SQLException;
import java.util.List;
import java.util.function.Function;

import javax.swing.JPanel;

import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.ListCard;
import sers.ui.look.ListTable;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;

/** A page with a searchable list, and the details of the selected item next to it. */
public abstract class ListPage<T> extends Page {

	private static final int WIDE = 330, NARROW = 296;

	public final ListTable<T> list;
	public final TextBox search;
	protected final Details details = new Details(WIDE);
	private final ListCard card;
	private final JPanel tools = Stack.across(12);
	private final List<Choice<String>> filters;
	private boolean clearing;

	/** The first text is the hint in the search box; the other two are shown when the list is empty. */
	protected ListPage(MenuWindow window, Function<T, Object> identity, String hint, String nothing, String nothingHint, List<Choice<String>> filters) {
		super(window);
		this.filters = filters;
		list = new ListTable<>(identity);
		search = new TextBox(hint);
		search.setMaximumSize(new Dimension(360, 100));
		card = new ListCard(list, nothing, nothingHint, this::showEverything);
		tools.add(search, Stack.GROW);
		for (Choice<String> filter : filters) {
			tools.add(filter);
			filter.addActionListener(e -> {
				if (!clearing) {
					window.attempt(this::refresh);
				}
			});
		}
		search.onChange(() -> {
			if (!clearing) {
				list.search(search.getText());
			}
		});
		list.onChange(this::selectionChanged);
		add(tools, BorderLayout.NORTH);
		add(card, BorderLayout.CENTER);
		add(details, BorderLayout.EAST);
	}

	/** Reads the items that match the filters. */
	protected abstract List<T> load() throws SQLException;

	/** Fills in the details of the selected item, which is never null. */
	protected abstract void describe(T item, Details to);

	/** Puts something at the right end of the row with the search box. */
	protected final void tool(Component... parts) {
		Stack.space(tools);
		for (Component part : parts) {
			tools.add(part);
		}
	}

	/** Gives a filter other items after its first one. The chosen item stays chosen if it is still there. */
	protected final void refill(Choice<String> filter, List<String> items) {
		String before = filter.chosen();
		clearing = true;
		while (filter.getItemCount() > 1) {
			filter.removeItemAt(1);
		}
		items.forEach(filter::addItem);
		filter.setSelectedItem(items.contains(before) ? before : "");
		clearing = false;
	}

	@Override
	public void refresh() throws SQLException {
		list.show(load());
	}

	private void showEverything() {
		clearing = true;
		search.setText("");
		filters.forEach(f -> f.setSelectedIndex(0));
		clearing = false;
		list.search("");
		window.attempt(this::refresh);
	}

	private void selectionChanged() {
		card.update(!search.getText().isBlank() || filters.stream().anyMatch(f -> f.getSelectedIndex() > 0));
		T item = list.selected();
		details.setVisible(item != null);
		if (item != null) {
			details.clear();
			describe(item, details);
		}
		revalidate();
	}

	@Override
	public void fit(boolean compact) {
		details.setWide(compact ? NARROW : WIDE);
		list.setNarrow(compact);
		selectionChanged();
	}

	@Override
	public void find() {
		search.requestFocusInWindow();
		search.selectAll();
	}
}
