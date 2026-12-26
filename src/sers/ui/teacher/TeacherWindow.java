package sers.ui.teacher;

import java.sql.SQLException;
import java.util.List;

import javax.swing.JFrame;
import javax.swing.JLabel;

import sers.model.ClassList;
import sers.model.Teacher;
import sers.service.GradeBook;
import sers.service.SettingsService;
import sers.service.TeacherService;
import sers.ui.look.LineIcon;
import sers.ui.look.Theme;
import sers.ui.look.Windows;
import sers.ui.parts.GradesPage;
import sers.ui.parts.MenuWindow;

/** The teacher's window. Everything in it comes from their own grade book, so other classes never show up. */
public final class TeacherWindow extends MenuWindow {

	static final String HOME = "Home", STUDENTS = "My students", GRADES = "Grades";

	private final JLabel term;
	private final GradeBook book;
	private final GradesPage grades;
	private Teacher teacher;
	private List<ClassList> classes = List.of();

	/** Shows the window in place of the sign-in window. */
	public static void open(JFrame previous, Teacher teacher) {
		TeacherWindow window = new TeacherWindow(teacher);
		Windows.open(window, previous);
		window.go(HOME);
	}

	public TeacherWindow(Teacher teacher) {
		this(teacher, Theme.label("", Theme.text(15), Theme.MUTED));
	}

	private TeacherWindow(Teacher teacher, JLabel term) {
		super("Teacher", term);
		this.teacher = teacher;
		this.term = term;
		book = GradeBook.of(teacher);
		grades = new GradesPage(this, book, "You have no classes with enrolled students yet.");
		addPage(HOME, LineIcon.HOME, new HomePage(this));
		addPage(STUDENTS, LineIcon.PEOPLE, new Students(this));
		addPage(GRADES, LineIcon.PAPER, grades);
	}

	Teacher teacher() {
		return teacher;
	}

	/** The classes of every semester, newest first. */
	List<ClassList> classes() {
		return classes;
	}

	GradeBook book() {
		return book;
	}

	void openGrades(ClassList wanted) {
		go(GRADES);
		grades.show(wanted);
	}

	@Override
	protected void refreshWindow() throws SQLException {
		teacher = TeacherService.current(teacher.id());
		classes = book.classes(null);
		term.setText(SettingsService.current().term().toString());
		menu.count(GRADES, (int) classes.stream().filter(c -> !c.isGraded()).count());
	}
}
