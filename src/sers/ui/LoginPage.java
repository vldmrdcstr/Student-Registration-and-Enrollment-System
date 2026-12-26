package sers.ui;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.EventQueue;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingWorker;

import sers.model.Settings;
import sers.model.Student;
import sers.service.LoginService;
import sers.service.PasswordReset;
import sers.service.Passwords;
import sers.service.RuleException;
import sers.service.SettingsService;
import sers.ui.admin.AdminWindow;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.look.Notice;
import sers.ui.look.Para;
import sers.ui.look.PasswordBox;
import sers.ui.look.Picture;
import sers.ui.look.Problems;
import sers.ui.look.Scroll;
import sers.ui.look.Stack;
import sers.ui.look.TextBox;
import sers.ui.look.Theme;
import sers.ui.look.Windows;

/**
 * The first window: signing in, a forgotten password, and the way to the application form. Anything that can take a
 * moment runs in the background, so the window never freezes.
 */
public class LoginPage extends JFrame {

	private static final int WIDTH = 380; // of the form
	private static final String SIGN_IN = "sign in", FORGOT = "forgot", CODE = "code", NEW_PASSWORD = "new password";

	private final CardLayout cards = new CardLayout();
	private final JPanel forms = new JPanel(cards);
	private final PasswordReset reset = new PasswordReset();

	private final TextBox username = new TextBox("");
	private final PasswordBox password = new PasswordBox();
	private final Para usernameProblem = problem(), signInProblem = problem();
	private final FlatButton show = new FlatButton("Show", Kind.PLAIN, this::togglePassword);
	private final FlatButton signIn = new FlatButton("Sign in", Kind.MAIN, this::signIn);
	private final FlatButton apply = new FlatButton("Apply now", Kind.GOLD, this::openRegistration);
	private final Para enrollment = new Para(" ", 240, Theme.text(14), Theme.MUTED);
	private final Notice done = new Notice();
	private boolean shown;

	private final TextBox resetID = new TextBox("");
	private final Para resetProblem = problem();
	private final FlatButton sendCode = new FlatButton("Send the code", Kind.MAIN, this::sendCode);

	private final TextBox code = new TextBox("");
	private final Para codeProblem = problem();
	private final FlatButton confirmCode = new FlatButton("Continue", Kind.MAIN, this::confirmCode);

	private final JLabel newTitle = Theme.label("", Theme.title(32), Theme.BROWN);
	private final Para newText = new Para("", WIDTH, Theme.text(15), Theme.MUTED);
	private final PasswordBox newPassword = new PasswordBox(), again = new PasswordBox();
	private final Para newProblem = problem();
	private final FlatButton savePassword = new FlatButton("Save password", Kind.MAIN, this::saveNewPassword);
	private Runnable afterPassword = () -> { };

	public static void main(String[] args) {
		EventQueue.invokeLater(() -> open(null));
	}

	/** Shows the sign-in window in place of the previous one, which may be null. */
	public static void open(JFrame previous) {
		LoginPage page = new LoginPage();
		Windows.open(page, previous);
		page.username.requestFocusInWindow();
		page.start();
	}

	public LoginPage() {
		setTitle("Frances University (Sign In)");
		setDefaultCloseOperation(EXIT_ON_CLOSE);

		forms.setOpaque(false);
		forms.add(signInForm(), SIGN_IN);
		forms.add(forgotForm(), FORGOT);
		forms.add(codeForm(), CODE);
		forms.add(newPasswordForm(), NEW_PASSWORD);

		JPanel brand = Stack.across(12, new Picture("/images/logo.png", 52, 52, Picture.Fit.INSIDE),
				Stack.down(0, Theme.label("Frances University", Theme.serif(22), Theme.BROWN),
						Theme.label("Institute of Technology", Theme.text(13), Theme.MUTED)));
		JPanel words = Stack.down(0, Theme.label("New student?", Theme.strong(15), Theme.TEXT), enrollment);
		JPanel foot = new JPanel(new BorderLayout(16, 0));
		foot.setOpaque(false);
		foot.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createMatteBorder(1, 0, 0, 0, Theme.LINE),
				BorderFactory.createEmptyBorder(18, 0, 0, 0)));
		foot.add(words, BorderLayout.CENTER);
		foot.add(middle(apply), BorderLayout.EAST);

		JPanel side = Stack.down(24, brand);
		Stack.space(side);
		side.add(forms);
		Stack.space(side);
		side.add(foot);
		side.setBorder(BorderFactory.createEmptyBorder(36, 58, 36, 58));

		JPanel right = new JPanel(new BorderLayout());
		right.setBackground(Theme.GROUND);
		right.setBorder(BorderFactory.createMatteBorder(0, 6, 0, 0, Theme.GOLD));
		right.add(Scroll.down(side, Theme.GROUND));
		right.setPreferredSize(new java.awt.Dimension(WIDTH + 58 + 58 + 6, 600));

		JPanel page = new JPanel(new BorderLayout());
		page.setBackground(Theme.GROUND);
		page.add(new Picture("/images/login-bg.jpg", 100, 100, Picture.Fit.COVER), BorderLayout.CENTER);
		page.add(right, BorderLayout.EAST);
		setContentPane(page);
		getRootPane().setDefaultButton(signIn);
	}

	// ---- The forms ----

	private JComponent signInForm() {
		FlatButton forgot = new FlatButton("Forgot password?", Kind.LINK, () -> {
			resetID.setText(username.getText().trim());
			clear(resetProblem);
			show(FORGOT, sendCode, resetID);
		});
		JPanel passwordLabel = new JPanel(new BorderLayout());
		passwordLabel.setOpaque(false);
		passwordLabel.add(label("Password", password), BorderLayout.WEST);
		passwordLabel.add(forgot, BorderLayout.EAST);
		JPanel passwordRow = new JPanel(new BorderLayout(8, 0));
		passwordRow.setOpaque(false);
		passwordRow.add(password, BorderLayout.CENTER);
		passwordRow.add(show, BorderLayout.EAST);
		return Stack.down(18, Theme.label("Sign in", Theme.title(36), Theme.BROWN), done,
				Stack.down(5, label("Username or student ID", username), username, usernameProblem),
				Stack.down(5, passwordLabel, passwordRow, signInProblem), signIn);
	}

	private JComponent forgotForm() {
		return Stack.down(18, Theme.label("Forgot password", Theme.title(32), Theme.BROWN),
				new Para("Type your student ID. We will email you a 5-digit code to choose a new password.", WIDTH, Theme.text(15), Theme.MUTED),
				Stack.down(5, label("Student ID", resetID), resetID, resetProblem), sendCode, back());
	}

	private JComponent codeForm() {
		return Stack.down(18, Theme.label("Check your email", Theme.title(32), Theme.BROWN),
				new Para("We sent a 5-digit code to your email address. It works for 10 minutes.", WIDTH, Theme.text(15), Theme.MUTED),
				Stack.down(5, label("Code", code), code, codeProblem), confirmCode, back());
	}

	private JComponent newPasswordForm() {
		return Stack.down(18, newTitle, newText,
				Stack.down(5, label("New password (at least " + Passwords.MIN_LENGTH + " characters)", newPassword), newPassword),
				Stack.down(5, label("Type it again", again), again, newProblem), savePassword, back());
	}

	private JComponent back() {
		JPanel row = Stack.across(0, new FlatButton("Back to sign in", Kind.LINK, () -> show(SIGN_IN, signIn, username)));
		Stack.space(row);
		return row;
	}

	private static JLabel label(String text, JComponent field) {
		JLabel label = Theme.label(text, Theme.strong(15), Theme.TEXT);
		label.setLabelFor(field);
		return label;
	}

	/** Keeps a button at its own height, in the middle of the space it gets. */
	private static JComponent middle(Component button) {
		JPanel panel = new JPanel(new java.awt.GridBagLayout());
		panel.setOpaque(false);
		panel.add(button);
		return panel;
	}

	private static Para problem() {
		Para para = new Para("", WIDTH, Theme.strong(14), Theme.BAD);
		para.setVisible(false);
		return para;
	}

	private static void say(Para problem, String text) {
		problem.setText(text);
		problem.setVisible(true);
		problem.revalidate();
	}

	private static void clear(Para... problems) {
		for (Para problem : problems) {
			problem.setVisible(false);
		}
	}

	private void show(String form, FlatButton button, JComponent first) {
		cards.show(forms, form);
		getRootPane().setDefaultButton(button);
		first.requestFocusInWindow();
	}

	// ---- What the buttons do ----

	/** Runs the work in the background while the button shows a turning circle, then continues with the result. */
	private <T> void work(FlatButton button, String busy, Para problem, Callable<T> work, Consumer<T> then) {
		clear(problem);
		button.busy(busy);
		new SwingWorker<T, Void>() {
			@Override
			protected T doInBackground() throws Exception {
				return work.call();
			}

			@Override
			protected void done() {
				button.ready();
				try {
					then.accept(get());
				} catch (InterruptedException e) {
					Thread.currentThread().interrupt();
				} catch (ExecutionException e) {
					if (e.getCause() instanceof RuleException rule) {
						say(problem, rule.getMessage());
					} else if (e.getCause() instanceof SQLException sql) {
						say(problem, Problems.explain(sql));
					} else {
						e.getCause().printStackTrace();
						say(problem, "Something went wrong. Please try again.");
					}
				}
			}
		}.execute();
	}

	private record Start(Settings settings, boolean needsAdmin) {
	}

	/** Connects to the database, and asks for the administrator's password the first time the app runs. */
	private void start() {
		apply.setEnabled(false);
		work(signIn, "Connecting...", signInProblem, () -> new Start(SettingsService.current(), LoginService.needsFirstAdmin()), start -> {
			String closed = start.settings().closedReason(LocalDate.now());
			enrollment.setText(closed == null ? start.settings().term().semester() + " " + start.settings().term().schoolYear() + " is open."
					: closed);
			enrollment.revalidate();
			apply.setEnabled(closed == null);
			if (start.needsAdmin()) {
				askPassword("Welcome", "Choose a password for the administrator. The username is admin.", typed -> {
					LoginService.createFirstAdmin(typed);
					return "admin";
				});
			}
		});
	}

	private void togglePassword() {
		shown = !shown;
		password.reveal(shown);
		show.setText(shown ? "Hide" : "Show");
	}

	private void signIn() {
		String user = username.getText().trim();
		char[] typed = password.getPassword();
		username.setWrong(user.isEmpty());
		password.setWrong(typed.length == 0);
		clear(usernameProblem, signInProblem);
		done.clear();
		if (user.isEmpty()) {
			say(usernameProblem, "Enter your username.");
		}
		if (typed.length == 0) {
			say(signInProblem, "Enter your password.");
		}
		if (user.isEmpty() || typed.length == 0) {
			(user.isEmpty() ? username : password).requestFocusInWindow();
			return;
		}
		record Found(boolean admin, Student student) {
		}
		work(signIn, "Signing in...", signInProblem, () -> LoginService.isAdmin(user, typed) ? new Found(true, null)
				: new Found(false, LoginService.signIn(user, typed)), found -> {
					if (found.admin()) {
						AdminWindow.open(this);
					} else if (found.student() != null) {
						openStudent(found.student());
					} else {
						password.setWrong(true);
						password.setText("");
						password.requestFocusInWindow();
						say(signInProblem, "That username and password do not match.");
					}
				});
	}

	private void openStudent(Student student) {
		try {
			StudentPage.open(student);
			dispose();
		} catch (SQLException e) {
			say(signInProblem, Problems.explain(e));
		}
	}

	private void openRegistration() {
		work(apply, "Opening...", signInProblem, SettingsService::openTerm, term -> {
			RegistrationPage.open(term);
			dispose();
		});
	}

	private void sendCode() {
		String id = resetID.getText().trim();
		if (id.isEmpty()) {
			say(resetProblem, "Enter your student ID.");
			return;
		}
		work(sendCode, "Sending...", resetProblem, () -> {
			reset.start(id);
			return id;
		}, sent -> {
			code.setText("");
			clear(codeProblem);
			show(CODE, confirmCode, code);
		});
	}

	private void confirmCode() {
		if (reset.isCorrect(code.getText().trim())) {
			askPassword("New password", "Your code is correct. Choose a new password.", typed -> {
				reset.finish(typed);
				return "";
			});
		} else if (reset.isActive()) {
			say(codeProblem, "That code is not correct. Please try again.");
		} else {
			show(FORGOT, sendCode, resetID);
			say(resetProblem, "This code no longer works. Please ask for a new one.");
		}
	}

	private interface PasswordUse {
		/** Saves the password and returns the username to fill in, if there is one. */
		String save(char[] password) throws SQLException;
	}

	private void askPassword(String title, String text, PasswordUse use) {
		newTitle.setText(title);
		newText.setText(text);
		newPassword.setText("");
		again.setText("");
		clear(newProblem);
		afterPassword = () -> {
			char[] typed = newPassword.getPassword();
			work(savePassword, "Saving...", newProblem, () -> use.save(typed), user -> {
				username.setText(user);
				password.setText("");
				show(SIGN_IN, signIn, user.isEmpty() ? username : password);
				done.say(user.isEmpty() ? "Your password was changed. You can sign in now." : "Your password is saved. You can sign in now.", null);
			});
		};
		show(NEW_PASSWORD, savePassword, newPassword);
	}

	private void saveNewPassword() {
		char[] typed = newPassword.getPassword();
		boolean small = typed.length < Passwords.MIN_LENGTH, different = !Arrays.equals(typed, again.getPassword());
		newPassword.setWrong(small);
		again.setWrong(!small && different);
		if (small) {
			say(newProblem, "Please use at least " + Passwords.MIN_LENGTH + " characters.");
		} else if (different) {
			say(newProblem, "The two passwords are not the same.");
		} else {
			afterPassword.run();
		}
	}
}
