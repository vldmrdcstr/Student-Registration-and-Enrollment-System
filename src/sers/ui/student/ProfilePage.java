package sers.ui.student;


import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.JPanel;

import sers.model.Enrollment;
import sers.model.Student;
import sers.service.StudentService;
import sers.ui.look.Card;
import sers.ui.look.Details;
import sers.ui.look.Field;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Para;
import sers.ui.look.Popup;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.util.Checks;
import sers.util.Names;

/** What the student can change, next to what only the registrar can. */
final class ProfilePage extends Page {

	private final TextBox first = new TextBox(""), middle = new TextBox(""), last = new TextBox(""), born = new TextBox("MM/dd/yyyy"),
			email = new TextBox(""), phone = new TextBox("");
	private final Para age = new Para(" ", 200, Theme.text(15), Theme.MUTED);
	private final Map<String, Field> fields = new LinkedHashMap<>();
	private final Details facts = new Details(330) {
		@Override
		protected boolean scrolls() {
			return false; // the whole page does
		}
	};
	private List<String> saved = List.of();

	ProfilePage(StudentWindow window) {
		super(window);
		field("fname", "First name", first, "");
		field("mname", "Middle name", middle, "Leave empty if you have none");
		field("lname", "Last name", last, "");
		field("dob", "Date of birth", born, "For example 02/28/2006");
		field("email", "Email", email, "We send news about your enrollment here");
		field("phone", "Phone", phone, "");
		born.onChange(() -> age.setText(Checks.age(born.getText()) < 0 ? " " : Checks.age(born.getText()) + " years old"));
		JPanel names = Field.row(fields.get("fname"), fields.get("mname"), fields.get("lname"));
		JPanel birth = Field.row(fields.get("dob"), Stack.down(4, Theme.label("Age", Theme.strong(15), Theme.TEXT), age), new JPanel(null) {
			@Override
			public boolean isOpaque() {
				return false;
			}
		});
		JPanel contact = Field.row(fields.get("email"), fields.get("phone"));
		Card card = Card.down(12, Theme.heading("Personal information"), names, birth, contact,
				left(new FlatButton("Save changes", Kind.MAIN, this::save)));
		JPanel left = Stack.top(card), columns = Stack.across(24);
		left.setMaximumSize(WIDEST);
		columns.add(left, Stack.GROW);
		columns.add(Stack.top(facts));
		add(Scroll.down(columns, Theme.GROUND));
	}

	private void field(String column, String name, TextBox box, String hint) {
		fields.put(column, new Field(name, box, hint));
	}

	@Override
	public void fit(boolean compact) {
		super.fit(compact);
		facts.setWide(textWidth() + 40);
		describe();
	}

	private void describe() {
		Enrollment e = window.enrollment();
		facts.clear().title("Your studies", "Ask the registrar if something is wrong here.").row("Student ID", window.student().studentID())
				.row("Program", "BS " + Names.shortProgram(e.program())).row("College", college(e.program())).row("Year level", Names.shortYear(e.yearLevel()))
				.row("Semester", e.term()).row("Type", e.type());
		if (e.isRegular()) {
			facts.row("Block", e.block());
		}
	}

	private static String college(String program) {
		return program.equals("Bachelor of Science in Computer Engineering") ? "Engineering" : "Informatics and Computing Sciences";
	}

	@Override
	public void refresh() {
		Student s = window.student();
		first.setText(s.firstName());
		middle.setText(s.middleName());
		last.setText(s.lastName());
		born.setText(s.birthDate());
		email.setText(s.email());
		phone.setText(s.phone());
		saved = typed();
		describe();
	}

	private List<String> typed() {
		return List.of(first.getText().trim(), middle.getText().trim(), last.getText().trim(), born.getText().trim(), email.getText().trim(),
				phone.getText().trim());
	}

	@Override
	public boolean mayLeave() {
		return saved.isEmpty() || saved.equals(typed())
				|| Popup.confirm(window, "Leave without saving?", "What you changed is not saved yet.", "Leave without saving");
	}

	private void save() {
		List<String> t = typed();
		Student s = window.student();
		Student changed = new Student(s.id(), s.studentID(), t.get(0), t.get(1), t.get(2), t.get(3), t.get(4), t.get(5), s.program());
		Map<String, String> problems = StudentService.checkProfile(changed);
		fields.forEach((column, field) -> field.wrong(problems.get(column)));
		window.quiet();
		if (!problems.isEmpty()) {
			fields.get(problems.keySet().iterator().next()).focus();
		} else if (window.attempt(() -> StudentService.saveProfile(changed))) {
			window.update();
			window.say("Your profile is saved.", null);
		}
	}
}
