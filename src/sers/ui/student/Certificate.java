package sers.ui.student;

import java.awt.BorderLayout;
import java.awt.GridLayout;
import java.util.List;
import java.util.Locale;

import javax.swing.BorderFactory;
import javax.swing.JPanel;

import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Student;
import sers.service.PaymentService;
import sers.ui.look.Picture;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.util.Names;

/** The Certificate of Registration, the way it is printed. */
final class Certificate extends JPanel {

	Certificate(Student student, Enrollment enrollment, List<EnrolledCourse> courses) {
		super(new BorderLayout());
		setOpaque(false);
		JPanel brand = Stack.across(12, new Picture("/images/logo.png", 52, 52, Picture.Fit.INSIDE),
				Stack.down(0, Theme.label("Frances University", Theme.serif(22), Theme.BROWN),
						Theme.label("Institute of Technology", Theme.text(13), Theme.MUTED)));
		Stack.space(brand);
		brand.add(Stack.top(Theme.label(enrollment.status().toUpperCase(Locale.ENGLISH), Theme.strong(16), Theme.BROWN)));

		JPanel facts = new JPanel(new GridLayout(0, 2, 24, 12));
		facts.setOpaque(false);
		fact(facts, "Name", student.lastFirst().toUpperCase(Locale.ENGLISH));
		fact(facts, "Student ID", student.studentID());
		fact(facts, "Program", "BS " + Names.shortProgram(enrollment.program()));
		fact(facts, "Year level", Names.shortYear(enrollment.yearLevel()));
		fact(facts, "Semester", enrollment.term().toString());
		fact(facts, enrollment.isRegular() ? "Block" : "Type", enrollment.isRegular() ? enrollment.block() : enrollment.type());

		PlainTable table = new PlainTable().column("Course", 34).column("Schedule", 27).column("Room", 15).number("Units", 8).number("Fee (Php)", 13);
		int units = 0, fees = PaymentService.MISCELLANEOUS;
		for (EnrolledCourse c : courses) {
			table.row(new TwoLines(c.course().name(), c.course().code()), new TwoLines(c.course().day(), c.course().time()), c.course().room(),
					c.course().units(), number(c.fee()));
			units += c.course().units();
			fees += c.fee();
		}
		table.row("Miscellaneous fees", null, null, null, number(PaymentService.MISCELLANEOUS));
		table.total("Total", null, null, units, number(fees));

		JPanel top = Stack.down(20, brand, Theme.label("Certificate of Registration", Theme.title(26), Theme.BROWN), facts);
		top.setBorder(BorderFactory.createEmptyBorder(24, 20, 0, 20));
		JPanel all = Stack.down(22, top, table);
		all.setBorder(BorderFactory.createEmptyBorder(0, 8, 16, 8));
		add(all);
	}

	private static void fact(JPanel facts, String name, String value) {
		facts.add(Stack.down(1, Theme.label(name, Theme.text(13), Theme.MUTED), Theme.label(value, Theme.strong(15), Theme.TEXT)));
	}

	private static String number(int amount) {
		return Names.money(amount).replace("Php ", "");
	}
}
