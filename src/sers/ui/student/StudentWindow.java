package sers.ui.student;

import java.sql.SQLException;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLabel;

import sers.model.Enrollment;
import sers.model.Student;
import sers.service.EnrollmentService;
import sers.service.StudentService;
import sers.ui.look.Chip;
import sers.ui.look.Choice;
import sers.ui.look.LineIcon;
import sers.ui.look.Theme;
import sers.ui.look.Windows;
import sers.ui.parts.MenuWindow;

/** The student's window. The pages show one semester at a time, which can be chosen at the top. */
public final class StudentWindow extends MenuWindow {

	static final String HOME = "Home", COURSES = "Courses and grades", FEES = "Fees", CERTIFICATE = "Certificate",
			PROFILE = "My profile", HELP = "Help and support";

	private final JLabel term; // instead of the choice, while there is only one semester
	private final Choice<Enrollment> semester;
	private final Chip status;
	private final CoursesPage courses = new CoursesPage(this);
	private Student student;
	private Enrollment enrollment; // the semester on the screen
	private boolean filling; // true while the program changes the choice, not the student

	/** Shows the window in place of the sign-in window. */
	public static void open(JFrame previous, Student student) throws SQLException {
		StudentWindow window = new StudentWindow(student);
		Windows.open(window, previous);
		window.go(HOME);
	}

	public StudentWindow(Student student) throws SQLException {
		this(student, Theme.label("", Theme.text(15), Theme.MUTED), new Choice<>(List.of(), StudentWindow::name), new Chip());
	}

	private StudentWindow(Student student, JLabel term, Choice<Enrollment> semester, Chip status) throws SQLException {
		super("Student", term, semester, status);
		this.student = student;
		this.term = term;
		this.semester = semester;
		this.status = status;
		semester.getAccessibleContext().setAccessibleName("Semester");
		semester.addActionListener(e -> chooseSemester());
		showNewest();
		addPage(HOME, LineIcon.HOME, new HomePage(this));
		addPage(COURSES, LineIcon.BOOK, courses);
		addPage(FEES, LineIcon.MONEY, new FeesPage(this));
		addPage(CERTIFICATE, LineIcon.RIBBON, new CertificatePage(this));
		addPage(PROFILE, LineIcon.PERSON, new ProfilePage(this));
		addPage(HELP, LineIcon.QUESTION, new HelpPage(this));
	}

	private static String name(Enrollment enrollment) {
		return enrollment.term().semester() + " " + enrollment.term().schoolYear();
	}

	Student student() {
		return student;
	}

	Enrollment enrollment() {
		return enrollment;
	}

	/** Makes the newest semester the one on the screen. */
	void showNewest() throws SQLException {
		enrollment = EnrollmentService.ofStudent(student.id()).get(0);
	}

	void showGrades() {
		go(COURSES);
		courses.showGrades();
	}

	private void chooseSemester() {
		if (filling || semester.chosen() == null) {
			return;
		}
		if (mayLeave()) {
			enrollment = semester.chosen();
			update();
		} else {
			filling = true;
			semester.setSelectedItem(enrollment);
			filling = false;
		}
	}

	/** The registrar may have changed something since the last time, so everything is read again. */
	@Override
	protected void refreshWindow() throws SQLException {
		student = StudentService.find(student.studentID());
		List<Enrollment> all = EnrollmentService.ofStudent(student.id());
		int shown = enrollment.id();
		enrollment = all.stream().filter(e -> e.id() == shown).findFirst().orElse(all.get(0));
		filling = true;
		semester.removeAllItems();
		all.forEach(semester::addItem);
		semester.setSelectedItem(enrollment);
		filling = false;
		semester.setVisible(all.size() > 1);
		term.setVisible(all.size() == 1);
		term.setText(name(enrollment));
		status.set(switch (enrollment.status()) {
		case Enrollment.PENDING -> "Waiting for approval";
		case Enrollment.COURSE_PENDING -> "Waiting for courses";
		case Enrollment.REJECTED -> "Not accepted";
		default -> enrollment.status();
		}, enrollment.isEnrolled());
	}
}
