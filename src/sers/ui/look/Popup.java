package sers.ui.look;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dialog;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.sql.SQLException;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;

import sers.service.RuleException;

/** Small windows for messages and questions, in the style of the new screens. */
public final class Popup {

	/** Returns what is wrong with the answer, or null if it is fine and the window can close. "" keeps it open without a message. */
	public interface Check {
		String problem() throws SQLException;
	}

	private Popup() {
	}

	public static void tell(Component parent, String title, String message) {
		show(parent, title, message(message), "OK", null, FlatButton.Kind.MAIN, () -> null);
	}

	/** Returns true if the user pressed the "yes" button, which should say what will happen. */
	public static boolean confirm(Component parent, String title, String question, String yes) {
		return show(parent, title, message(question), yes, "Cancel", FlatButton.Kind.MAIN, () -> null);
	}

	/** Shows a form. The window stays open, with the reason in red, until the check passes or the user cancels. */
	public static boolean ask(Component parent, String title, JComponent form, String yes, FlatButton.Kind kind, Check check) {
		return show(parent, title, form, yes, "Cancel", kind, check);
	}

	/** Shows something to read. */
	public static void read(Component parent, String title, JComponent content) {
		show(parent, title, content, "Close", null, FlatButton.Kind.PLAIN, () -> null);
	}

	private static JComponent message(String text) {
		// Long texts wrap at this width. HTML labels need a fixed one.
		boolean wide = text.length() > 60 && text.lines().anyMatch(line -> line.length() > 60);
		return html("<html>" + (wide ? "<div style='width:330px'>" : "<div>") + Theme.html(text) + "</div></html>");
	}

	/** The only labels that understand HTML. Everything a person typed has to go through Theme.html first. */
	private static JLabel html(String text) {
		JLabel label = new JLabel(text);
		label.setFont(Theme.text(15));
		label.setForeground(Theme.TEXT);
		return label;
	}

	private static boolean show(Component parent, String title, JComponent content, String yes, String no, FlatButton.Kind kind,
			Check check) {
		Window owner = parent instanceof Window w ? w : parent == null ? null : SwingUtilities.getWindowAncestor(parent);
		JDialog dialog = new JDialog(owner, title, Dialog.ModalityType.APPLICATION_MODAL);
		boolean[] answer = new boolean[1];
		JLabel problem = html("");
		problem.setFont(Theme.strong(14));
		problem.setForeground(Theme.BAD);
		problem.setVisible(false);

		FlatButton accept = new FlatButton(yes, kind, () -> {
			String wrong;
			try {
				wrong = check.problem();
			} catch (RuleException e) {
				wrong = e.getMessage();
			} catch (SQLException e) {
				wrong = Problems.explain(e);
			}
			if (wrong == null) {
				answer[0] = true;
				dialog.dispose();
			} else {
				problem.setText("<html><div style='width:300px'>" + Theme.html(wrong) + "</div></html>");
				problem.setVisible(!wrong.isEmpty());
				dialog.pack();
			}
		});
		JPanel buttons = Stack.across(10);
		Stack.space(buttons);
		if (no != null) {
			buttons.add(new FlatButton(no, FlatButton.Kind.PLAIN, dialog::dispose));
		}
		buttons.add(accept);

		JPanel panel = new JPanel(new BorderLayout(0, 20));
		panel.setBackground(Color.WHITE);
		panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 20, 24));
		panel.add(Stack.down(14, Theme.label(title, Theme.strong(19), Theme.TEXT), content, problem), BorderLayout.CENTER);
		panel.add(buttons, BorderLayout.SOUTH);

		dialog.setContentPane(panel);
		dialog.setIconImage(Picture.icon());
		dialog.getRootPane().setDefaultButton(accept);
		dialog.getRootPane().registerKeyboardAction(e -> dialog.dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
				JComponent.WHEN_IN_FOCUSED_WINDOW);
		dialog.setDefaultCloseOperation(JDialog.DISPOSE_ON_CLOSE);
		dialog.setResizable(false);
		dialog.pack();
		if (dialog.getWidth() < 380) {
			dialog.setSize(380, dialog.getHeight());
		}
		dialog.setLocationRelativeTo(parent);
		dialog.setVisible(true); // waits here until the window is closed
		return answer[0];
	}
}
