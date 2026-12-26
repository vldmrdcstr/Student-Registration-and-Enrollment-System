package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.GridBagLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.sql.SQLException;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import sers.ui.LoginPage;
import sers.ui.look.LineIcon;
import sers.ui.look.Notice;
import sers.ui.look.Popup;
import sers.ui.look.Sidebar;
import sers.ui.look.Stack;
import sers.ui.look.Theme;

/** A window with the menu on the left, and one page at a time next to it. */
public abstract class MenuWindow extends JFrame {

	private static final int SMALL = 1120; // narrower windows only show the icons of the menu

	protected final Sidebar menu;
	private final Map<String, MenuPage> pages = new LinkedHashMap<>();
	private final CardLayout cards = new CardLayout();
	private final JPanel content = new JPanel(cards);
	private final JLabel title = Theme.label("", Theme.title(32), Theme.BROWN);
	private final Notice notice = new Notice();
	private final JPanel right = new JPanel(new BorderLayout(0, 18));
	private String current = "";
	private Boolean compact;

	/** The role is the small text at the top of the menu. The heading is shown at the right end of the page's title. */
	protected MenuWindow(String role, JComponent... heading) {
		setTitle("Frances University (" + role + ")");
		menu = new Sidebar(role, this::logOut);
		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (mayLeave()) {
					System.exit(0);
				}
			}
		});

		JPanel head = Stack.across(12);
		head.add(title, Stack.GROW);
		for (JComponent part : heading) {
			JPanel middle = new JPanel(new GridBagLayout());
			middle.setOpaque(false);
			middle.add(part);
			head.add(middle);
		}
		content.setOpaque(false);
		right.setBackground(Theme.GROUND);
		right.add(Stack.down(12, head, notice), BorderLayout.NORTH);
		right.add(content, BorderLayout.CENTER);
		JPanel page = new JPanel(new BorderLayout());
		page.add(menu, BorderLayout.WEST);
		page.add(right, BorderLayout.CENTER);
		setContentPane(page);

		page.addComponentListener(new ComponentAdapter() {
			@Override
			public void componentResized(ComponentEvent e) {
				fit(page.getWidth());
			}
		});
		key(page, KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), this::reload);
		key(page, KeyStroke.getKeyStroke(KeyEvent.VK_F, InputEvent.CTRL_DOWN_MASK), () -> page().find());
		fit(SMALL + 1);
	}

	private static void key(JComponent page, KeyStroke key, Runnable action) {
		page.registerKeyboardAction(e -> action.run(), key, JComponent.WHEN_IN_FOCUSED_WINDOW);
	}

	protected final void addPage(String name, LineIcon icon, MenuPage page) {
		pages.put(name, page);
		content.add(page, name);
		menu.add(name, icon, () -> go(name));
		page.fit(compact);
	}

	private void fit(int width) {
		boolean small = width <= SMALL;
		if (compact == null || compact != small) {
			compact = small;
			menu.setCompact(small);
			right.setBorder(BorderFactory.createEmptyBorder(18, small ? 24 : 32, 28, small ? 24 : 32));
			pages.values().forEach(p -> p.fit(small));
			revalidate();
		}
	}

	private MenuPage page() {
		return pages.get(current);
	}

	/** Asks before something on the open page gets lost. */
	protected final boolean mayLeave() {
		return current.isEmpty() || page().mayLeave();
	}

	/** Opens a page, unless the user wants to stay because something is not saved. */
	public final void go(String name) {
		if (!mayLeave()) {
			return;
		}
		current = name;
		notice.clear();
		menu.select(name);
		cards.show(content, name);
		update();
	}

	/** Reads the page again, for example because somebody else changed something. */
	private void reload() {
		if (mayLeave()) {
			update();
		}
	}

	/** Reads what is shown in the heading and the menu. Runs before the page itself is read. */
	protected abstract void refreshWindow() throws SQLException;

	/** Shows the newest data on the page, in the menu and in the heading. */
	public final void update() {
		attempt(() -> {
			refreshWindow();
			page().refresh();
		});
		title.setText(page().title() == null ? current : page().title());
	}

	public final boolean attempt(Dialogs.Task task) {
		return Dialogs.attempt(this, task);
	}

	/** Says what just happened. Undo may be null. */
	public final void say(String message, Runnable undo) {
		notice.say(message, undo);
	}

	/** Says what just happened, with a button for what to do next. */
	public final void say(String message, String button, Runnable action) {
		notice.say(message, button, action);
	}

	/** Takes the last message away, because it is not true any more. */
	public final void quiet() {
		notice.clear();
	}

	private void logOut() {
		if (mayLeave() && Popup.confirm(this, "Log out", "Do you want to log out?", "Log out")) {
			LoginPage.open(this);
		}
	}
}
