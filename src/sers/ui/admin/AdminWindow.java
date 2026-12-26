package sers.ui.admin;

import java.sql.SQLException;
import java.time.LocalDate;

import javax.swing.JFrame;
import javax.swing.JLabel;

import sers.model.Settings;
import sers.model.Waiting;
import sers.service.GradeBook;
import sers.service.OverviewService;
import sers.service.SettingsService;
import sers.ui.look.Chip;
import sers.ui.look.LineIcon;
import sers.ui.look.Theme;
import sers.ui.look.Windows;
import sers.ui.parts.GradesPage;
import sers.ui.parts.MenuWindow;

/** The administrator's window. */
public final class AdminWindow extends MenuWindow {

	static final String HOME = "Home", APPLICANTS = "Applicants", IRREGULAR = "Irregular students", ENROLLED = "Enrolled students",
			DROPS = "Drop requests", COURSES = "Courses", TEACHERS = "Teachers", GRADES = "Grades", REFUNDS = "Refunds", ACTIVITY = "Activity", SETTINGS = "Settings";

	private final JLabel term;
	private final Chip open;

	/** Shows the window in place of the sign-in window. */
	public static void open(JFrame previous) {
		AdminWindow window = new AdminWindow();
		Windows.open(window, previous);
		window.go(HOME);
	}

	public AdminWindow() {
		this(Theme.label("", Theme.text(15), Theme.MUTED), new Chip());
	}

	private AdminWindow(JLabel term, Chip open) {
		super("Administrator", term, open);
		this.term = term;
		this.open = open;
		addPage(HOME, LineIcon.HOME, new HomePage(this));
		menu.group("Enrollment");
		addPage(APPLICANTS, LineIcon.PEOPLE, new Applicants(this));
		addPage(IRREGULAR, LineIcon.CHECKLIST, new Irregular(this));
		addPage(ENROLLED, LineIcon.CAP, new Enrolled(this));
		addPage(DROPS, LineIcon.MINUS, new Drops(this));
		menu.group("Records");
		addPage(COURSES, LineIcon.BOOK, new Courses(this));
		addPage(TEACHERS, LineIcon.BOARD, new Teachers(this));
		addPage(GRADES, LineIcon.PAPER, new GradesPage(this, GradeBook.ADMIN, "There are no enrolled students to grade yet."));
		addPage(REFUNDS, LineIcon.MONEY, new Refunds(this));
		addPage(ACTIVITY, LineIcon.CLOCK, new ActivityPage(this));
		addPage(SETTINGS, LineIcon.SLIDERS, new SettingsPage(this));
	}

	/** Shows the semester that is open, and how many things are waiting on each page. */
	@Override
	protected void refreshWindow() throws SQLException {
		Settings settings = SettingsService.current();
		term.setText(settings.term().semester() + " " + settings.term().schoolYear());
		String closed = settings.closedReason(LocalDate.now());
		open.set(closed == null ? "Enrollment open" : "Enrollment closed", closed == null);
		open.setToolTipText(closed);
		Waiting waiting = OverviewService.waiting();
		menu.count(APPLICANTS, waiting.applicants());
		menu.count(IRREGULAR, waiting.irregular());
		menu.count(DROPS, waiting.drops());
		menu.count(GRADES, waiting.classes());
		menu.count(REFUNDS, waiting.refunds());
	}
}
