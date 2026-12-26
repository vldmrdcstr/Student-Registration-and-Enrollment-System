package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.GridLayout;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import sers.model.Enrollment;
import sers.model.Student;
import sers.ui.look.Picture;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.util.Names;

/** Something about a student's semester that is made for printing. It starts with the school, a title and the student. */
public abstract class Sheet extends JPanel {

	private final JPanel all;

	/** The corner is a short text at the top right. */
	protected Sheet(String title, String corner, Student student, Enrollment enrollment) {
		super(new BorderLayout());
		setOpaque(false);
		JPanel brand = Stack.across(12, new Picture("/images/logo.png", 52, 52, Picture.Fit.INSIDE),
				Stack.down(0, Theme.label("Frances University", Theme.serif(22), Theme.BROWN),
						Theme.label("Institute of Technology", Theme.text(13), Theme.MUTED)));
		Stack.space(brand);
		brand.add(Stack.top(Theme.label(corner.toUpperCase(Locale.ENGLISH), Theme.strong(16), Theme.BROWN)));

		JPanel facts = new JPanel(new GridLayout(0, 2, 24, 12));
		facts.setOpaque(false);
		fact(facts, "Name", student.lastFirst().toUpperCase(Locale.ENGLISH));
		fact(facts, "Student ID", student.studentID());
		fact(facts, "Program", "BS " + Names.shortProgram(enrollment.program()));
		fact(facts, "Year level", Names.shortYear(enrollment.yearLevel()));
		fact(facts, "Semester", enrollment.term().toString());
		fact(facts, enrollment.isRegular() ? "Block" : "Type", enrollment.isRegular() ? enrollment.block() : enrollment.type());

		JPanel top = Stack.down(20, brand, Theme.label(title, Theme.title(26), Theme.BROWN), facts);
		top.setBorder(BorderFactory.createEmptyBorder(24, 20, 0, 20));
		all = Stack.down(22, top);
		all.setBorder(BorderFactory.createEmptyBorder(0, 8, 16, 8));
		add(all);
	}

	private static void fact(JPanel facts, String name, String value) {
		facts.add(Stack.down(1, Theme.label(name, Theme.text(13), Theme.MUTED), Theme.label(value, Theme.strong(15), Theme.TEXT)));
	}

	/** Adds something below everything else. */
	protected final void below(Component part) {
		all.add(part);
	}
}
