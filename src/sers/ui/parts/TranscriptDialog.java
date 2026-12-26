package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.table.DefaultTableModel;

import sers.model.EnrolledCourse;
import sers.model.Grades;
import sers.model.TermGrades;

/** Lists a student's grades in every semester, with their averages. */
public final class TranscriptDialog {

	private TranscriptDialog() {
	}

	public static void show(Component parent, List<TermGrades> history) {
		if (history.isEmpty()) {
			JOptionPane.showMessageDialog(parent, "You will see your grades here once you are enrolled.");
			return;
		}
		List<Object[]> rows = new ArrayList<>();
		List<EnrolledCourse> all = new ArrayList<>();
		for (TermGrades term : history) {
			for (EnrolledCourse c : term.courses()) {
				rows.add(new Object[] { term.term(), c.course().code(), c.course().name(), c.course().units(),
						c.grade() == null ? "" : c.grade(), c.result() });
			}
			rows.add(new Object[] { term.term(), "", "Average of this semester", "", Grades.average(term.courses()), "" });
			all.addAll(term.courses());
		}
		JTable table = new JTable(new DefaultTableModel(
				new String[] { "Semester", "Course Code", "Course Name", "Units", "Grade", "Result" }, 0));
		Tables.fill(table, rows, row -> row);
		table.setRowHeight(26);
		JScrollPane scroll = new JScrollPane(table);
		scroll.setPreferredSize(new Dimension(820, 340));

		JPanel panel = new JPanel(new BorderLayout(0, 10));
		panel.add(new JLabel("General weighted average (GWA): " + Grades.average(all)
				+ "     1.00 is the highest, 3.00 the lowest pass, 5.00 failed, INC incomplete"), BorderLayout.NORTH);
		panel.add(scroll, BorderLayout.CENTER);
		JOptionPane.showMessageDialog(parent, panel, "My Grades", JOptionPane.PLAIN_MESSAGE);
	}
}
