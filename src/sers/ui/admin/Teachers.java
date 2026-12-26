package sers.ui.admin;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

import javax.swing.JLabel;

import sers.model.Course;
import sers.model.Login;
import sers.model.Teacher;
import sers.service.TeacherService;
import sers.ui.look.CopyText;
import sers.ui.look.Details;
import sers.ui.look.Field;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Popup;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.parts.ListPage;
import sers.ui.parts.MenuWindow;
import sers.util.Names;

/** The accounts of the teachers, and the courses each of them teaches. */
final class Teachers extends ListPage<Teacher> {

	private final JLabel without = Theme.label("", Theme.text(14), Theme.MUTED);
	private List<Course> courses = List.of();

	Teachers(MenuWindow window) {
		super(window, Teacher::id, "Search teachers", "There are no teacher accounts yet", "Add the first one with the button above.", List.of());
		tool(without, new FlatButton("Add a teacher", Kind.MAIN, this::add));
		list.twoLines("Teacher", 30, Teacher::name, Teacher::username)
				.number("Courses", 10, Teacher::courses)
				.column("Account", 14, Teacher::account)
				.onOpen(() -> chooseCourses(list.selected()));
	}

	@Override
	protected List<Teacher> load() throws SQLException {
		courses = TeacherService.courses();
		long open = courses.stream().filter(c -> c.offered() && c.teacherID() == null).count();
		without.setText(open == 0 ? "" : Names.count((int) open, "open course has", "open courses have") + " no teacher account");
		return TeacherService.list();
	}

	@Override
	protected void describe(Teacher t, Details to) {
		to.title(t.name(), t.username()).row("Account", t.account());
		if (!t.active()) {
			to.note("Cannot sign in. The courses and grades stay as they are.");
		} else if (t.newPassword()) {
			to.note("Has not signed in with the new password yet.");
		}
		if (t.active()) {
			to.buttons(new FlatButton("Choose courses", Kind.MAIN, () -> chooseCourses(t)), new FlatButton("Edit", Kind.PLAIN, () -> edit(t)));
			to.buttons(new FlatButton("New password", Kind.PLAIN, () -> resetPassword(t)), new FlatButton("Close account", Kind.DANGER, () -> close(t)));
		} else {
			to.buttons(new FlatButton("Open account", Kind.MAIN, () -> open(t)), new FlatButton("Edit", Kind.PLAIN, () -> edit(t)));
		}
		to.heading("Courses");
		List<Course> own = courses.stream().filter(c -> c.teacherID() != null && c.teacherID() == t.id()).toList();
		if (own.isEmpty()) {
			to.note("None yet.");
		}
		for (Course c : own) {
			to.item(c.name(), c.code() + ", " + Names.programCode(c.program()) + " " + c.yearLevel() + ", " + c.semester()
					+ (c.offered() ? "" : " (closed)") + "\n" + c.day() + ", " + c.time());
		}
	}

	// ---- Accounts ----

	/** Asks for the name and username. Returns false if the user cancelled. */
	private boolean ask(String title, String yes, TextBox name, TextBox username, Popup.Check save) {
		return Popup.ask(window, title, Stack.down(8, new Field("Name", name, "Students see this name on their courses"),
				new Field("Username", username, "For signing in, for example msantos")), yes, Kind.MAIN, save);
	}

	private void add() {
		TextBox name = new TextBox(""), username = new TextBox("");
		Login[] login = new Login[1];
		boolean saved = ask("Add a teacher", "Add", name, username, () -> {
			login[0] = TeacherService.add(name.getText(), username.getText());
			return null;
		});
		if (!saved) {
			return;
		}
		String who = name.getText().trim();
		showLogin(who, login[0]);
		window.attempt(() -> {
			Teacher teacher = TeacherService.list().stream().filter(t -> t.username().equals(login[0].username())).findFirst().orElseThrow();
			List<Course> named = TeacherService.coursesNamed(who);
			boolean give = !named.isEmpty() && Popup.confirm(window, "Give the courses to this account?",
					Names.count(named.size(), "course already says", "courses already say") + " \"" + who + "\" as the instructor.", "Give them");
			if (give) {
				TeacherService.changeCourses(teacher.id(), named.stream().map(Course::id).toList(), Set.of());
			}
			search.setText("");
			window.update();
			list.choose(teacher.id());
			window.say(who + " was added" + (give ? " and has " + Names.count(named.size(), "course", "courses") + "."
					: ". Choose their courses next."), null);
		});
	}

	/** The password is not stored anywhere readable, so this is the only time it can be seen. */
	private void showLogin(String name, Login login) {
		Popup.read(window, "Login for " + name, Stack.down(6,
				new Para("Write this down and give it to the teacher. The password is only shown once.", 380, Theme.strong(15), Theme.BAD),
				Theme.label("Username", Theme.text(14), Theme.MUTED), new CopyText(login.username()),
				Theme.label("Password", Theme.text(14), Theme.MUTED), new CopyText(login.password()),
				new Para("The first time they sign in, they choose their own password.", 380, Theme.text(15), Theme.MUTED)));
	}

	private void edit(Teacher t) {
		TextBox name = new TextBox(""), username = new TextBox("");
		name.setText(t.name());
		username.setText(t.username());
		if (ask("Edit " + t.name(), "Save", name, username, () -> {
			TeacherService.change(t.id(), name.getText(), username.getText());
			return null;
		})) {
			window.update();
			window.say(name.getText().trim() + " was changed.", null);
		}
	}

	private void resetPassword(Teacher t) {
		if (!Popup.confirm(window, "New password", "Give " + t.name() + " a new password? The old one stops working right away.", "New password")) {
			return;
		}
		Login[] login = new Login[1];
		if (window.attempt(() -> login[0] = TeacherService.resetPassword(t.id()))) {
			showLogin(t.name(), login[0]);
			window.update();
			window.say(t.name() + " has a new password.", null);
		}
	}

	private void close(Teacher t) {
		String stay = t.courses() == 0 ? "" : " " + Names.count(t.courses(), "course stays", "courses stay")
				+ " in their name until you give " + (t.courses() == 1 ? "it" : "them") + " to somebody else.";
		if (Popup.confirm(window, "Close this account?", t.name() + " cannot sign in any more." + stay, "Close account")
				&& window.attempt(() -> TeacherService.setActive(t.id(), false))) {
			window.update();
			window.say("The account of " + t.name() + " is closed.", () -> open(t));
		}
	}

	private void open(Teacher t) {
		if (window.attempt(() -> TeacherService.setActive(t.id(), true))) {
			window.update();
			window.say("The account of " + t.name() + " is open again.", null);
		}
	}

	// ---- Courses ----

	private void chooseCourses(Teacher t) {
		if (t == null || !t.active()) {
			return;
		}
		window.attempt(() -> {
			CourseTicks ticks = new CourseTicks(t, TeacherService.courses());
			boolean saved = Popup.ask(window, "Courses of " + t.name(), ticks, "Save", Kind.MAIN, () -> {
				Set<Integer> added = new TreeSet<>(ticks.after()), removed = new TreeSet<>(ticks.before());
				added.removeAll(ticks.before());
				removed.removeAll(ticks.after());
				List<String> warnings = TeacherService.warnings(t.id(), added, removed);
				if (!warnings.isEmpty() && !Popup.confirm(window, "Please check these courses", CourseForm.few(warnings), "Save anyway")) {
					return "";
				}
				TeacherService.changeCourses(t.id(), added, removed);
				return null;
			});
			if (saved) {
				window.update();
				window.say("The courses of " + t.name() + " are saved.", null);
			}
		});
	}
}
