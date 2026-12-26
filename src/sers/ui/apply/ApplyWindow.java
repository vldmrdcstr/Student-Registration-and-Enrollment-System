package sers.ui.apply;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;

import sers.model.Login;
import sers.model.Term;
import sers.service.RegistrationService;
import sers.service.RuleException;
import sers.ui.LoginPage;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Popup;
import sers.ui.look.Problem;
import sers.ui.look.Problems;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.look.Windows;
import sers.ui.look.Work;
import sers.util.Names;

/** The application form for new students, one step at a time. Nothing is saved before the last step. */
public final class ApplyWindow extends JFrame {

	static final int WIDTH = 780; // wider fields are harder to read

	private final Map<String, String> form = new LinkedHashMap<>(); // by the column names of the applicants table
	private final FeesStep fees;
	private final DoneStep done = new DoneStep();
	private final List<Step> steps;
	private final StepList list;
	private final CardLayout cards = new CardLayout();
	private final JPanel content = new JPanel(cards);
	private final JLabel title = Theme.label("", Theme.title(32), Theme.BROWN);
	private final Problem problem = new Problem(WIDTH);
	private final FlatButton back = new FlatButton("Back", Kind.PLAIN, () -> go(current() - 1));
	private final FlatButton next = new FlatButton("Continue", Kind.MAIN, this::next);
	private int current;
	private boolean sending;

	/** Shows the form in place of the sign-in window. */
	public static void open(JFrame previous, Term term) {
		ApplyWindow window = new ApplyWindow(term);
		Windows.open(window, previous);
		window.go(0);
	}

	public ApplyWindow(Term term) {
		setTitle("Frances University (Application)");
		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (mayLeave()) {
					System.exit(0);
				}
			}
		});
		fees = new FeesStep(term);
		steps = List.of(new PersonStep(), new FamilyStep(), new ProgramStep(term), new ReviewStep(), fees, done);
		list = new StepList(steps.subList(0, steps.size() - 1), this::go, this::leave);
		content.setOpaque(false);
		for (Step step : steps) {
			content.add(Scroll.down(Stack.top(narrow(step)), Theme.GROUND), step.name);
		}
		JPanel buttons = Stack.across(10, back, next);
		JPanel foot = narrow(Stack.down(12, problem, withSpace(buttons)));
		JPanel right = new JPanel(new BorderLayout(0, 18));
		right.setBackground(Theme.GROUND);
		right.setBorder(BorderFactory.createEmptyBorder(18, 32, 24, 32));
		right.add(title, BorderLayout.NORTH);
		right.add(content, BorderLayout.CENTER);
		right.add(foot, BorderLayout.SOUTH);
		JPanel page = new JPanel(new BorderLayout());
		page.add(list, BorderLayout.WEST);
		page.add(right, BorderLayout.CENTER);
		setContentPane(page);
		getRootPane().setDefaultButton(next);
	}

	private static JPanel narrow(Component part) {
		JPanel row = Stack.across(0);
		part.setMaximumSize(new Dimension(WIDTH, Integer.MAX_VALUE));
		row.add(part, Stack.GROW);
		return row;
	}

	private static JPanel withSpace(JPanel row) {
		Stack.space(row);
		return row;
	}

	private int current() {
		return current;
	}

	private boolean isSent() {
		return steps.get(current) == done;
	}

	/** Shows a step without checking the open one. What was typed stays. */
	private void go(int number) {
		if (sending) {
			return;
		}
		steps.get(current).read(form);
		Step step = steps.get(number);
		problem.clear();
		try {
			step.open(form);
		} catch (RuleException e) {
			problem.say(e.getMessage());
			return;
		} catch (SQLException e) {
			problem.say(Problems.explain(e));
			return;
		}
		current = number;
		list.show(number, isSent());
		title.setText(isSent() ? "Thank you" : step.name);
		back.setVisible(number > 0 && !isSent());
		next.setText(step.button());
		cards.show(content, step.name);
		for (Component c : content.getComponents()) {
			if (c.isVisible() && c instanceof JScrollPane scroll) {
				scroll.getVerticalScrollBar().setValue(0);
			}
		}
		revalidate();
		SwingUtilities.invokeLater(step::start); // the step has to be on the screen first
	}

	private void next() {
		if (isSent()) {
			LoginPage.open(this);
			return;
		}
		Step step = steps.get(current);
		step.read(form);
		problem.clear();
		Map<String, String> problems = step.check(form);
		step.mark(problems);
		if (!problems.isEmpty()) {
			problem.say("Please check the fields in red.");
			return;
		}
		try {
			step.finish(form);
			if (step == fees) {
				send(fees.payment(form.get("type")));
			} else {
				go(current + 1);
			}
		} catch (RuleException e) {
			problem.say(e.getMessage());
		} catch (SQLException e) {
			problem.say(Problems.explain(e));
		}
	}

	private record Sent(Login login, boolean emailed) {
	}

	private void send(int payment) {
		if (!Popup.confirm(this, "Send your application?", "It goes to the registrar, and you cannot change it here after that."
				+ (payment > 0 ? "\nYou pay " + Names.money(payment) + " now." : ""), "Send")) {
			return;
		}
		Map<String, String> ready = Map.copyOf(form);
		sending = true;
		back.setEnabled(false);
		Work.run(next, "Sending...", problem, () -> {
			try {
				Login login = RegistrationService.register(ready, payment);
				return new Sent(login, RegistrationService.emailLogin(ready, login));
			} finally {
				SwingUtilities.invokeLater(() -> {
					sending = false;
					back.setEnabled(true);
				});
			}
		}, sent -> {
			sending = false;
			done.show(sent.login(), ready.get("email"), sent.emailed());
			go(steps.size() - 1);
		});
	}

	private boolean mayLeave() {
		if (sending) {
			return false; // the login would be lost
		}
		if (isSent()) {
			return true;
		}
		steps.get(current).read(form);
		boolean empty = steps.stream().limit(3).allMatch(this::isEmpty);
		return empty || Popup.confirm(this, "Leave the form?", "What you typed will not be saved.", "Leave");
	}

	private boolean isEmpty(Step step) {
		Map<String, String> typed = new LinkedHashMap<>();
		step.read(typed);
		typed.keySet().removeAll(List.of("semester", "schoolyear"));
		return typed.values().stream().allMatch(String::isEmpty);
	}

	private void leave() {
		if (mayLeave()) {
			LoginPage.open(this);
		}
	}
}
