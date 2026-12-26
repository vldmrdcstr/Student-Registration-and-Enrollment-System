package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.DefaultCellEditor;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import sers.model.ClassList;
import sers.model.ClassMember;
import sers.model.EnrolledCourse;
import sers.model.Grades;
import sers.model.Term;
import sers.service.GradeService;

/** Where the administrator enters grades: choose a semester and a course, then fill in the class. */
public final class GradesDialog {

	private static final int GRADE = 2; // the column that can be edited

	private final Component parent;
	private final JComboBox<Term> terms = new JComboBox<>();
	private final JComboBox<ClassList> classes = new JComboBox<>();
	private final JPanel panel = new JPanel(new BorderLayout(0, 10));
	private final JTable table;
	private List<ClassMember> members = List.of(); // the items behind the table
	private Term shownTerm;
	private ClassList shownClass;
	private boolean loading; // true while the boxes are changed by the program, not by the administrator

	private GradesDialog(Component parent, List<Term> choices) {
		this.parent = parent;
		terms.setModel(new DefaultComboBoxModel<>(choices.toArray(new Term[0])));
		classes.setMaximumRowCount(20);
		terms.addActionListener(e -> choose());
		classes.addActionListener(e -> choose());

		table = new JTable(new DefaultTableModel(new String[] { "Student ID", "Fullname", "Grade", "Course Status" }, 0));
		JComboBox<String> grades = new JComboBox<>();
		grades.addItem("");
		Grades.ALL.forEach(grades::addItem);
		grades.setMaximumRowCount(12);
		table.getColumnModel().getColumn(GRADE).setCellEditor(new DefaultCellEditor(grades));
		table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);

		JPanel boxes = new JPanel(new GridLayout(0, 1, 0, 6));
		boxes.add(terms);
		boxes.add(classes);
		boxes.add(new JLabel("Click a grade to change it. 1.00 is the highest, 3.00 the lowest pass, 5.00 failed, INC incomplete."));
		JScrollPane scroll = new JScrollPane(table);
		scroll.setPreferredSize(new Dimension(760, 340));
		panel.add(boxes, BorderLayout.NORTH);
		panel.add(scroll, BorderLayout.CENTER);
	}

	public static void show(Component parent) throws SQLException {
		List<Term> terms = GradeService.terms();
		if (terms.isEmpty()) {
			JOptionPane.showMessageDialog(parent, "There are no enrolled students to grade yet.");
			return;
		}
		GradesDialog dialog = new GradesDialog(parent, terms);
		dialog.load(terms.get(0), 0);
		dialog.run();
	}

	private void run() {
		String[] buttons = { "Save Grades", "Close" };
		while (true) {
			int answer = JOptionPane.showOptionDialog(parent, panel, "Grades", JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
					null, buttons, buttons[0]);
			finishTyping();
			if (answer == 0) {
				save();
			} else if (mayLeave()) {
				return;
			}
		}
	}

	/** Shows another semester or course, unless there are unsaved grades the administrator wants to keep. */
	private void choose() {
		if (loading) {
			return;
		}
		Term term = (Term) terms.getSelectedItem();
		ClassList course = (ClassList) classes.getSelectedItem();
		finishTyping();
		if (mayLeave()) {
			Dialogs.attempt(panel, () -> load(term, term.equals(shownTerm) && course != null ? course.course().id() : 0));
		} else {
			loading = true;
			terms.setSelectedItem(shownTerm);
			classes.setSelectedItem(shownClass);
			loading = false;
		}
	}

	/** Fills the boxes and the table. A courseID of 0 means the first course of that semester. */
	private void load(Term term, int courseID) throws SQLException {
		List<ClassList> found = GradeService.classes(term);
		ClassList course = found.stream().filter(c -> c.course().id() == courseID).findFirst()
				.orElse(found.isEmpty() ? null : found.get(0));
		members = course == null ? List.of() : GradeService.members(course.course().id(), term);
		shownTerm = term;
		shownClass = course;
		loading = true;
		terms.setSelectedItem(term);
		classes.setModel(new DefaultComboBoxModel<>(found.toArray(new ClassList[0])));
		classes.setSelectedItem(course);
		loading = false;
		Tables.fill(table, members, m -> new Object[] { m.student().studentID(), m.student().lastFirst(), text(m.grade()), m.status() });
		table.setRowHeight(28);
	}

	private void finishTyping() {
		if (table.isEditing()) {
			table.getCellEditor().stopCellEditing();
		}
	}

	private boolean mayLeave() {
		return changes().isEmpty() || Dialogs.confirm(panel.isShowing() ? panel : parent,
				"Some grades are not saved yet. Leave without saving them?");
	}

	/** The class members whose grade is not the saved one any more, with the new grade. */
	private Map<ClassMember, String> changes() {
		Map<ClassMember, String> changes = new LinkedHashMap<>();
		for (int row = 0; row < members.size(); row++) {
			String grade = text(table.getModel().getValueAt(row, GRADE));
			if (!grade.equals(text(members.get(row).grade()))) {
				changes.put(members.get(row), grade);
			}
		}
		return changes;
	}

	private void save() {
		Map<Integer, String> grades = new LinkedHashMap<>();
		List<String> replaced = new ArrayList<>();
		for (Map.Entry<ClassMember, String> change : changes().entrySet()) {
			ClassMember member = change.getKey();
			if (!member.status().equals(EnrolledCourse.ACTIVE)) {
				JOptionPane.showMessageDialog(parent, member.student().lastFirst()
						+ " asked to drop this course. Please decide that under Drop Requests first.");
				return;
			}
			grades.put(member.enrolledCourseID(), change.getValue());
			if (member.grade() != null) {
				replaced.add(member.student().lastFirst() + ": " + member.grade() + " to "
						+ (change.getValue().isEmpty() ? "no grade" : change.getValue()));
			}
		}
		if (grades.isEmpty()) {
			JOptionPane.showMessageDialog(parent, "There are no new grades to save.");
			return;
		}
		if (!replaced.isEmpty() && !Dialogs.confirm(parent, "These students already had a grade. Change it?\n\n"
				+ String.join("\n", replaced.subList(0, Math.min(10, replaced.size())))
				+ (replaced.size() > 10 ? "\n...and " + (replaced.size() - 10) + " more" : ""))) {
			return;
		}
		boolean saved = Dialogs.attempt(parent, () -> GradeService.save(grades));
		if (saved && Dialogs.attempt(parent, () -> load(shownTerm, shownClass.course().id()))) {
			JOptionPane.showMessageDialog(parent, grades.size() == 1 ? "1 grade saved." : grades.size() + " grades saved.");
		}
	}

	private static String text(Object value) {
		return value == null ? "" : value.toString();
	}
}
