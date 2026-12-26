package sers.ui.parts;

import java.awt.Color;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import sers.model.EnrolledCourse;
import sers.model.Grades;
import sers.model.Student;
import sers.model.TermGrades;
import sers.service.Reports;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

/** A student's grades of one semester, the way they are printed. */
public final class GradeSlip extends Sheet {

	private GradeSlip(Student student, TermGrades grades) {
		super("Grade Slip", "", student, grades.enrollment());
		PlainTable table = new PlainTable().column("Course", 54).number("Units", 9).number("Grade", 11).number("Result", 20);
		int units = 0;
		for (EnrolledCourse c : grades.courses()) {
			table.row(new TwoLines(c.course().name(), c.course().code()), c.course().units(), c.grade() == null || c.isDropped() ? "" : c.grade(),
					c.result());
			units += c.isDropped() ? 0 : c.course().units();
		}
		below(table.total("Weighted average", units, Grades.average(grades.courses())));

		JPanel notes = Stack.down(4, note("1.00 is the highest grade and 3.00 the lowest pass. 5.00 is failed, and INC is incomplete."));
		if (!grades.isComplete()) {
			notes.add(note("Some grades are not in yet, so the average can still change."));
		}
		notes.add(note("Printed on " + Reports.today() + "."));
		notes.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));
		below(notes);

		JPanel line = Stack.down(4, Theme.label("Registrar", Theme.text(14), Theme.MUTED));
		line.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.TEXT),
				BorderFactory.createEmptyBorder(4, 0, 0, 150))); // room to sign
		JPanel sign = Stack.across(0);
		Stack.space(sign);
		sign.add(line);
		sign.setBorder(BorderFactory.createEmptyBorder(34, 20, 8, 20));
		below(sign);
	}

	private static Para note(String text) {
		return new Para(text, Paper.WIDTH - 56, Theme.text(13), Theme.MUTED);
	}

	/** Shows the grade slip first, with a button to print it. */
	public static void show(MenuWindow window, Student student, TermGrades grades) {
		if (!grades.hasGrades()) {
			Popup.tell(window, "No grades yet", student.firstLast() + " has no grades for " + grades.term() + " yet.");
			return;
		}
		JScrollPane preview = Scroll.down(new GradeSlip(student, grades), Color.WHITE);
		preview.setPreferredSize(new Dimension(Paper.WIDTH + 14, Math.max(280, Math.min(640, window.getHeight() - 240))));
		preview.setBorder(BorderFactory.createLineBorder(Theme.LINE));
		if (Popup.ask(window, "Grade slip", preview, "Print", Kind.MAIN, () -> null)) {
			Paper.print(window, "Grade slip of " + student.firstLast(), new GradeSlip(student, grades));
		}
	}
}
