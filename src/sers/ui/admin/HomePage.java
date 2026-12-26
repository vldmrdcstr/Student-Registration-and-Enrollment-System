package sers.ui.admin;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import sers.model.Course;
import sers.model.Waiting;
import sers.service.OverviewService;
import sers.ui.look.Card;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.util.Names;

/** What waits for the administrator, and how full the university is. */
final class HomePage extends Page {

	private static final List<String> YEARS = List.of("1st", "2nd", "3rd", "4th");

	private final JPanel waiting = Stack.down(0), enrolled = Stack.down(0), full = Stack.down(0);

	HomePage(AdminWindow window) {
		super(window);
		JPanel columns = new JPanel(new GridLayout(1, 2, 24, 0));
		columns.setOpaque(false);
		columns.add(top(card(waiting)));
		columns.add(top(Stack.down(24, card(enrolled), card(full))));
		add(Scroll.down(columns, Theme.GROUND));
	}

	private static Card card(JPanel rows) {
		Card card = new Card(new BorderLayout());
		card.add(rows);
		return card;
	}

	/** Keeps the component at its own height instead of stretching it. */
	private static JPanel top(Component content) {
		JPanel panel = new JPanel(new BorderLayout());
		panel.setOpaque(false);
		panel.add(content, BorderLayout.NORTH);
		return panel;
	}

	@Override
	void refresh() throws SQLException {
		Waiting w = OverviewService.waiting();
		Map<String, Map<String, Integer>> counts = OverviewService.enrolled();
		List<Course> courses = OverviewService.almostFull();

		waiting.removeAll();
		waiting.add(heading("Waiting for you"));
		task(w.applicants(), "New applicant", "New applicants", "Accept or reject their application", "Review", AdminWindow.APPLICANTS);
		task(w.irregular(), "Irregular student", "Irregular students", "Accepted, but no courses chosen yet", "Choose courses",
				AdminWindow.IRREGULAR);
		task(w.classes(), "Class without all grades", "Classes without all grades", "Students cannot enroll again until these are in",
				"Enter grades", AdminWindow.GRADES);
		task(w.drops(), "Drop request", "Drop requests", "The class cannot be graded until you decide", "Decide", AdminWindow.DROPS);
		task(w.refunds(), "Refund to give back", "Refunds to give back", "Rejected after paying, or paid too much", "See refunds",
				AdminWindow.REFUNDS);
		if (waiting.getComponentCount() == 1) {
			waiting.add(message("Nothing is waiting. You are all caught up."));
		}

		enrolled.removeAll();
		enrolled.add(heading("Enrolled this semester"));
		enrolled.add(line("Program", YEARS, "All", true, Theme.SOFT_LINE));
		int[] totals = new int[YEARS.size()];
		for (String program : Names.PROGRAMS) {
			Map<String, Integer> years = counts.getOrDefault(program, Map.of());
			int[] row = YEARS.stream().mapToInt(y -> years.getOrDefault(y + " Year", 0)).toArray();
			for (int i = 0; i < row.length; i++) {
				totals[i] += row[i];
			}
			enrolled.add(numbers(Names.shortProgram(program), row, Theme.SOFT_LINE));
		}
		enrolled.add(numbers("All programs", totals, Theme.EDGE));

		full.removeAll();
		full.add(heading("Classes almost full"));
		if (courses.isEmpty()) {
			full.add(message("Every class still has enough seats."));
		} else {
			full.add(line("Class", List.of(), "Seats left", true, Theme.SOFT_LINE));
			for (Course c : courses) {
				full.add(line(c.code() + " " + c.name(), List.of(), Math.max(0, c.slots() - c.taken()) + " of " + c.slots(), false, Theme.SOFT_LINE));
			}
		}
		revalidate();
		repaint();
	}

	private static JLabel heading(String text) {
		JLabel label = Theme.heading(text);
		label.setBorder(BorderFactory.createEmptyBorder(16, 20, 12, 20));
		return label;
	}

	private static Component message(String text) {
		JLabel label = Theme.label(text, Theme.text(15), Theme.MUTED);
		label.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SOFT_LINE),
				BorderFactory.createEmptyBorder(16, 20, 20, 20)));
		return label;
	}

	/** One thing to do, with a button that opens its page. Nothing is shown when the count is 0. */
	private void task(int count, String one, String many, String reason, String button, String page) {
		if (count == 0) {
			return;
		}
		JLabel number = Theme.label(String.valueOf(count), Theme.title(28), Theme.BROWN);
		number.setHorizontalAlignment(SwingConstants.RIGHT);
		number.setPreferredSize(new Dimension(Math.max(44, number.getPreferredSize().width), 40));
		JPanel words = Stack.down(1, Theme.label(count == 1 ? one : many, Theme.strong(15), Theme.TEXT),
				new Para(reason, 160, Theme.text(14), Theme.MUTED));
		JPanel right = new JPanel(new GridBagLayout());
		right.setOpaque(false);
		right.add(new FlatButton(button, Kind.PLAIN, () -> window.go(page)));
		JPanel row = new JPanel(new BorderLayout(16, 0));
		row.setBackground(Color.WHITE);
		row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.SOFT_LINE),
				BorderFactory.createEmptyBorder(12, 16, 12, 20)));
		row.add(number, BorderLayout.WEST);
		row.add(words, BorderLayout.CENTER);
		row.add(right, BorderLayout.EAST);
		waiting.add(row);
	}

	private static Component numbers(String name, int[] counts, Color line) {
		int all = java.util.Arrays.stream(counts).sum();
		return line(name, java.util.Arrays.stream(counts).mapToObj(String::valueOf).toList(), String.valueOf(all), false, line);
	}

	private static Component line(String name, List<String> cells, String last, boolean head, Color line) {
		boolean total = line == Theme.EDGE;
		JPanel right = Stack.across(4);
		for (String cell : cells) {
			right.add(cell(cell, 36, head, total));
		}
		right.add(cell(last, cells.isEmpty() ? 90 : 46, head, total));
		JLabel first = Theme.label(name, head ? Theme.strong(13) : Theme.strong(15), head ? Theme.MUTED : Theme.TEXT);
		first.setToolTipText(head ? null : name);
		JPanel row = new JPanel(new BorderLayout(8, 0));
		row.setBackground(Color.WHITE);
		row.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(head ? 0 : 1, 0, 0, 0, line),
				BorderFactory.createEmptyBorder(head ? 2 : 10, 20, head ? 8 : 11, 20)));
		row.add(first, BorderLayout.CENTER);
		row.add(right, BorderLayout.EAST);
		return row;
	}

	private static JLabel cell(String text, int width, boolean head, boolean total) {
		JLabel label = Theme.label(text, head ? Theme.strong(13) : total ? Theme.strong(15) : Theme.text(15), head ? Theme.MUTED : Theme.TEXT);
		label.setHorizontalAlignment(SwingConstants.RIGHT);
		label.setPreferredSize(new Dimension(width, label.getPreferredSize().height));
		return label;
	}
}
