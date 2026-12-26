package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.EnrolledCourse;
import sers.model.GradeChange;
import sers.model.Grades;
import sers.model.Term;
import sers.service.GradeBook;
import sers.service.Reports;
import sers.ui.look.Card;
import sers.ui.look.Choice;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.ListTable;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.util.Names;

/** Where grades are entered: choose a semester and a class on the left, then fill in the grades. */
public final class GradesPage extends Page {

	private static final String NO_GRADE = "";
	private final GradeBook book;
	private final String noClasses;
	private static final int WIDE = 310, NARROW = 264;

	/** One student in the class, with the box for the grade. */
	private final class Row {
		final ClassMember member;
		final Choice<String> grade = new Choice<>(Stream.concat(Stream.of(NO_GRADE), Grades.ALL.stream()).toList(), g -> g.isEmpty() ? "-" : g);
		final JLabel result = Theme.label("", Theme.strong(15), Theme.TEXT);

		Row(ClassMember member) {
			this.member = member;
			grade.setSelectedItem(saved());
			grade.setPreferredSize(new Dimension(104, Theme.CONTROL));
			grade.setMaximumRowCount(12);
			grade.getAccessibleContext().setAccessibleName("Grade of " + member.student().lastFirst());
			grade.addActionListener(e -> changed());
			// A student who asked to drop the course cannot be graded yet
			grade.setEnabled(member.status().equals(EnrolledCourse.ACTIVE));
			grade.addFocusListener(new FocusAdapter() {
				@Override
				public void focusGained(FocusEvent e) {
					((JComponent) grade.getParent()).scrollRectToVisible(grade.getBounds());
				}
			});
			describe();
		}

		String saved() {
			return member.grade() == null ? NO_GRADE : member.grade();
		}

		boolean isChanged() {
			return !grade.chosen().equals(saved());
		}

		void describe() {
			String g = grade.chosen();
			boolean drop = !grade.isEnabled();
			result.setText(drop ? "Asked to drop" : g.isEmpty() ? "No grade yet" : g.equals(Grades.INCOMPLETE) ? "Incomplete"
					: Grades.isPassed(g) ? "Passed" : "Failed");
			result.setForeground(drop || g.isEmpty() || g.equals(Grades.INCOMPLETE) ? Theme.MUTED : Grades.isPassed(g) ? Theme.INFO_TEXT : Theme.BAD);
			grade.setMarked(isChanged());
		}
	}

	private final JPanel terms = new JPanel(new BorderLayout());
	private Choice<Term> term = new Choice<>(List.of(), Term::toString);
	private final Choice<String> program = programs();
	private final ListTable<ClassList> classes = new ListTable<>(c -> c.course().id());
	private final JPanel left = new JPanel(new BorderLayout(0, 12));
	private final CardLayout cards = new CardLayout();
	private final Card right = new Card(cards);
	private final JLabel nothing = Theme.label("", Theme.text(15), Theme.MUTED);

	private final JLabel className = Theme.heading(""), about = Theme.label("", Theme.text(14), Theme.MUTED);
	private final JPanel names = Stack.down(0);
	private final JScrollPane scroll = Scroll.down(names, Color.WHITE);
	private final JLabel unsaved = Theme.label("", Theme.strong(15), Theme.TEXT);
	private final FlatButton undo = new FlatButton("Undo changes", Kind.PLAIN, this::undoChanges);
	private final FlatButton save = new FlatButton("Save grades", Kind.MAIN, this::save);

	private List<ClassList> all = List.of();
	private ClassList shown; // the class on the right
	private String shownProgram = "";
	private List<Row> rows = List.of();
	private boolean loading; // true while the program changes the lists, not the user

	/** The text is shown while there is nothing to grade in any semester. */
	public GradesPage(MenuWindow window, GradeBook book, String noClasses) {
		super(window);
		this.book = book;
		this.noClasses = noClasses;
		scroll.setVerticalScrollBarPolicy(JScrollPane.VERTICAL_SCROLLBAR_ALWAYS); // keeps the boxes below their headings
		classes.twoLines("Class", 24, c -> c.course().name(), c -> c.course().code() + ", " + Names.programCode(c.course().program()) + " " + c.course().yearLevel())
				.column("Graded", 10, c -> c.graded() + " of " + c.students());
		classes.onChange(this::choose);
		program.addActionListener(e -> filter());
		terms.setOpaque(false);
		left.setOpaque(false);
		left.add(Stack.down(12, terms, program), BorderLayout.NORTH);
		Card list = new Card(new BorderLayout());
		list.add(Scroll.of(classes));
		left.add(list, BorderLayout.CENTER);

		JPanel head = new JPanel(new BorderLayout(16, 0));
		head.setOpaque(false);
		head.add(Stack.down(0, className, about, Theme.label("3.00 is the lowest pass. 5.00 is failed.", Theme.text(14), Theme.MUTED)),
				BorderLayout.CENTER);
		head.add(Stack.top(new FlatButton("Save as Excel", Kind.PLAIN, this::saveAsExcel)), BorderLayout.EAST);
		head.setBorder(BorderFactory.createEmptyBorder(14, 16, 10, 16));
		JPanel columns = line(label("Student"), label("Student ID"), label("Grade"), label("Result"));
		columns.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 1, 0, Theme.SOFT_LINE),
				BorderFactory.createEmptyBorder(8, 16, 8, 27)));
		JPanel foot = Stack.across(10, unsaved);
		Stack.space(foot);
		foot.add(undo);
		foot.add(save);
		foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.EDGE),
				BorderFactory.createEmptyBorder(12, 16, 12, 16)));
		JPanel sheet = new JPanel(new BorderLayout());
		sheet.setOpaque(false);
		sheet.add(Stack.down(0, head, columns), BorderLayout.NORTH);
		sheet.add(scroll, BorderLayout.CENTER);
		sheet.add(foot, BorderLayout.SOUTH);
		JPanel empty = new JPanel(new java.awt.GridBagLayout());
		empty.setOpaque(false);
		empty.add(nothing);
		right.add(sheet, "class");
		right.add(empty, "nothing");
		add(left, BorderLayout.WEST);
		add(right, BorderLayout.CENTER);
	}

	private static JLabel label(String text) {
		return Theme.label(text, Theme.strong(13), Theme.MUTED);
	}

	/** One line of the class: the name gets the space the other three leave. */
	private static JPanel line(JComponent name, JComponent id, JComponent grade, JComponent result) {
		int[] widths = { 92, 104, 104 };
		JComponent[] parts = { id, grade, result };
		JPanel line = Stack.across(14);
		line.add(name, Stack.GROW);
		for (int i = 0; i < parts.length; i++) {
			parts[i].setPreferredSize(new Dimension(widths[i], parts[i].getPreferredSize().height));
			line.add(parts[i]);
		}
		return line;
	}

	@Override
	public void fit(boolean compact) {
		left.setPreferredSize(new Dimension(compact ? NARROW : WIDE, 100));
	}

	@Override
	public void refresh() throws SQLException {
		List<Term> choices = book.terms();
		Term before = term.chosen();
		loading = true;
		term = new Choice<>(choices, Term::toString);
		term.getAccessibleContext().setAccessibleName("Semester");
		if (before != null && choices.contains(before)) {
			term.setSelectedItem(before);
		}
		Term[] last = { term.chosen() };
		term.addActionListener(e -> {
			if (!loading && term.chosen() != last[0]) {
				if (mayLeave()) {
					last[0] = term.chosen();
					window.attempt(this::load);
				} else {
					loading = true;
					term.setSelectedItem(last[0]);
					loading = false;
				}
			}
		});
		terms.removeAll();
		terms.add(term);
		loading = false;
		load();
	}

	/** Reads the classes of the chosen semester. The class that was open stays open. */
	private void load() throws SQLException {
		all = term.chosen() == null ? List.of() : book.classes(term.chosen());
		shown = null;
		rows = List.of();
		fillClasses();
	}

	private void filter() {
		if (loading) {
			return;
		}
		if (mayLeave()) {
			rows = List.of();
			shown = null;
			fillClasses();
		} else {
			loading = true;
			program.setSelectedItem(shownProgram);
			loading = false;
		}
	}

	private void fillClasses() {
		shownProgram = program.chosen();
		String wanted = chosen(program);
		classes.show(all.stream().filter(c -> wanted == null || c.course().program().equals(wanted)).toList());
	}

	/** Shows the selected class, unless there are unsaved grades the user wants to keep. */
	private void choose() {
		ClassList next = classes.selected();
		if (loading || next != null && shown != null && next.course().id() == shown.course().id()) {
			return;
		}
		if (shown != null && !mayLeave()) {
			loading = true;
			for (int row = 0; row < classes.getRowCount(); row++) {
				classes.setRowSelectionInterval(row, row);
				if (classes.selected().course().id() == shown.course().id()) {
					break;
				}
			}
			loading = false;
			return;
		}
		if (next == null) {
			shown = null;
			rows = List.of();
			nothing.setText(all.isEmpty() ? noClasses : "This program has no classes in this semester.");
			cards.show(right, "nothing");
			return;
		}
		window.attempt(() -> open(next));
	}

	private void open(ClassList next) throws SQLException {
		rows = book.members(next.course().id(), term.chosen()).stream().map(Row::new).toList();
		shown = next;
		className.setText(next.course().name());
		about.setText(next.course().code() + ", " + Names.shortProgram(next.course().program()));
		names.removeAll();
		for (Row row : rows) {
			JPanel line = line(Theme.label(row.member.student().lastFirst(), Theme.strong(15), Theme.TEXT),
					Theme.label(row.member.student().studentID()), row.grade, row.result);
			line.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(0, 0, 1, 0, Theme.SOFT_LINE),
					BorderFactory.createEmptyBorder(6, 16, 6, 16)));
			names.add(line);
		}
		scroll.getVerticalScrollBar().setValue(0);
		cards.show(right, "class");
		changed();
		right.revalidate();
		right.repaint();
	}

	private List<Row> changes() {
		return rows.stream().filter(Row::isChanged).toList();
	}

	private void changed() {
		rows.forEach(Row::describe);
		int count = changes().size();
		unsaved.setText(count == 0 ? "All grades are saved" : Names.count(count, "grade", "grades") + " not saved yet");
		unsaved.setForeground(count == 0 ? Theme.MUTED : Theme.TEXT);
		undo.setEnabled(count > 0);
		save.setEnabled(count > 0);
	}

	private void undoChanges() {
		rows.forEach(r -> r.grade.setSelectedItem(r.saved()));
	}

	@Override
	public boolean mayLeave() {
		if (changes().isEmpty()) {
			return true;
		}
		if (Popup.confirm(window, "Leave without saving?", Names.count(changes().size(), "grade is", "grades are") + " not saved yet.", "Leave without saving")) {
			undoChanges();
			return true;
		}
		return false;
	}

	private void save() {
		List<GradeChange> grades = new ArrayList<>();
		List<String> replaced = new ArrayList<>();
		for (Row row : changes()) {
			grades.add(new GradeChange(row.member.enrolledCourseID(), row.member.grade(), row.grade.chosen()));
			if (row.member.grade() != null) {
				replaced.add(row.member.student().lastFirst() + ": " + row.saved() + " to "
						+ (row.grade.chosen().isEmpty() ? "no grade" : row.grade.chosen()));
			}
		}
		if (!replaced.isEmpty() && !Popup.confirm(window, "Change saved grades?", "These students already had a grade:\n"
				+ replaced.stream().limit(10).collect(Collectors.joining("\n"))
				+ (replaced.size() > 10 ? "\n...and " + (replaced.size() - 10) + " more" : ""), "Change them")) {
			return;
		}
		if (window.attempt(() -> book.save(grades))) {
			int id = shown.course().id();
			rows = List.of(); // they are saved, so nothing has to be asked
			window.update();
			reopen(id);
			window.say(Names.count(grades.size(), "grade", "grades") + " saved.", null);
		}
	}

	private void saveAsExcel() {
		if (!changes().isEmpty()) {
			Popup.tell(window, "Save your grades first", "The Excel file only gets grades that are saved. "
					+ Names.count(changes().size(), "grade is", "grades are") + " not saved yet.");
			return;
		}
		window.attempt(() -> SaveFile.excel(window, "Class list " + shown.course().code() + " " + Names.programCode(shown.course().program())
				+ " " + shown.term().semester() + " " + shown.term().schoolYear(), Reports.classList(book, shown)));
	}

	/** Opens one class, from another page. */
	public void show(ClassList wanted) {
		term.setSelectedItem(wanted.term());
		program.setSelectedIndex(0);
		reopen(wanted.course().id());
	}

	private void reopen(int courseID) {
		for (int row = 0; row < classes.getRowCount(); row++) {
			if (classes.selected() != null && classes.selected().course().id() == courseID) {
				return;
			}
			classes.setRowSelectionInterval(row, row);
		}
	}
}
