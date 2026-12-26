package sers.ui.student;

import java.util.List;

import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Student;
import sers.service.PaymentService;
import sers.ui.look.PlainTable;
import sers.ui.look.PlainTable.TwoLines;
import sers.ui.parts.Sheet;
import sers.util.Names;

/** The Certificate of Registration, the way it is printed. */
final class Certificate extends Sheet {

	Certificate(Student student, Enrollment enrollment, List<EnrolledCourse> courses) {
		super("Certificate of Registration", enrollment.status(), student, enrollment);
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
		below(table);
	}

	private static String number(int amount) {
		return Names.money(amount).replace("Php ", "");
	}
}
