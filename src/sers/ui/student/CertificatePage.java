package sers.ui.student;

import java.awt.BorderLayout;
import java.sql.SQLException;
import java.util.List;

import sers.model.EnrolledCourse;
import sers.service.EnrollmentService;
import sers.ui.look.Card;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Theme;
import sers.ui.parts.Paper;

/** Shows the Certificate of Registration, and prints it. */
final class CertificatePage extends Page {

	CertificatePage(StudentWindow window) {
		super(window);
	}

	@Override
	public void refresh() throws SQLException {
		if (!window.enrollment().isEnrolled()) {
			fill(Card.down(4, Theme.heading("Your certificate is not ready yet"),
					new Para("It will be ready once your enrollment is approved.", 600, Theme.text(15), Theme.MUTED)));
			return;
		}
		List<EnrolledCourse> courses = EnrollmentService.courses(window.enrollment().id()).stream().filter(c -> !c.isDropped()).toList();
		Card sheet = new Card(new BorderLayout());
		sheet.setMaximumSize(WIDEST);
		sheet.add(new Certificate(window.student(), window.enrollment(), courses));
		fill(sheet, card("Print it", "It fits on one page. You can also choose \"Microsoft Print to PDF\" to save it as a file.",
				new FlatButton("Print", Kind.MAIN, () -> Paper.print(window, "Certificate of Registration",
						new Certificate(window.student(), window.enrollment(), courses)))));
	}
}
