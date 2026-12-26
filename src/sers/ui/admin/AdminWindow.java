package sers.ui.admin;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.KeyStroke;

import sers.model.Settings;
import sers.model.Waiting;
import sers.service.OverviewService;
import sers.service.SettingsService;
import sers.ui.LoginPage;
import sers.ui.look.Chip;
import sers.ui.look.LineIcon;
import sers.ui.look.Notice;
import sers.ui.look.Popup;
import sers.ui.look.Sidebar;
import sers.ui.look.Stack;
import sers.ui.look.Theme;
import sers.ui.look.Windows;
import sers.ui.parts.Dialogs;

/** The administrator's window: the menu on the left, and one page at a time next to it. */
public final class AdminWindow extends JFrame {

	static final String HOME = "Home", APPLICANTS = "Applicants", IRREGULAR = "Irregular students", ENROLLED = "Enrolled students",
			DROPS = "Drop requests", COURSES = "Courses", GRADES = "Grades", REFUNDS = "Refunds", SETTINGS = "Settings";

	private static final int SMALL = 1120; // narrower windows only show the icons of the menu

	private final Map<String, Page> pages = new LinkedHashMap<>();
	private final Sidebar menu = new Sidebar("Administrator", this::logOut);
	private final CardLayout cards = new CardLayout();
	private final JPanel content = new JPanel(cards);
	private final JLabel title = Theme.label("", Theme.title(32), Theme.BROWN);
	private final JLabel term = Theme.label("", Theme.text(15), Theme.MUTED);
	private final Chip open = new Chip();
	private final Notice notice = new Notice();
	private final JPanel right = new JPanel(new BorderLayout(0, 18));
	private String current = "";
	private Boolean compact;

	/** Shows the window in place of the sign-in window. */
	public static void open(JFrame previous) {
		AdminWindow window = new AdminWindow();
		Windows.open(window, previous);
		window.go(HOME);
	}

	public AdminWindow() {
		setTitle("Frances University (Administrator)");
		setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
		addWindowListener(new WindowAdapter() {
			@Override
			public void windowClosing(WindowEvent e) {
				if (current.isEmpty() || page().mayLeave()) {
					System.exit(0);
				}
			}
		});

		add(HOME, LineIcon.HOME, new HomePage(this));
		menu.group("Enrollment");
		add(APPLICANTS, LineIcon.PEOPLE, new Applicants(this));
		add(IRREGULAR, LineIcon.CHECKLIST, new Irregular(this));
		add(ENROLLED, LineIcon.CAP, new Enrolled(this));
		add(DROPS, LineIcon.MINUS, new Drops(this));
		menu.group("Records");
		add(COURSES, LineIcon.BOOK, new Courses(this));
		add(GRADES, LineIcon.PAPER, new GradesPage(this));
		add(REFUNDS, LineIcon.MONEY, new Refunds(this));
		add(SETTINGS, LineIcon.SLIDERS, new SettingsPage(this));
		content.setOpaque(false);

		JPanel head = Stack.across(12, title);
		Stack.space(head);
		head.add(term);
		JPanel middle = new JPanel(new java.awt.GridBagLayout());
		middle.setOpaque(false);
		middle.add(open);
		head.add(middle);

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

	private void add(String name, LineIcon icon, Page page) {
		pages.put(name, page);
		content.add(page, name);
		menu.add(name, icon, () -> go(name));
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

	private Page page() {
		return pages.get(current);
	}

	/** Opens a page, unless the user wants to stay because something is not saved. */
	void go(String name) {
		if (!current.isEmpty() && !page().mayLeave()) {
			return;
		}
		current = name;
		notice.clear();
		title.setText(name);
		menu.select(name);
		cards.show(content, name);
		update();
	}

	/** Reads the page again, for example because somebody else changed something. */
	private void reload() {
		if (page().mayLeave()) {
			update();
		}
	}

	/** Shows the newest data on the page, in the menu and in the heading. */
	void update() {
		attempt(() -> {
			page().refresh();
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
		});
	}

	boolean attempt(Dialogs.Task task) {
		return Dialogs.attempt(this, task);
	}

	/** Says what just happened. Undo may be null. */
	void say(String message, Runnable undo) {
		notice.say(message, undo);
	}

	private void logOut() {
		if (page().mayLeave() && Popup.confirm(this, "Log out", "Do you want to log out?", "Log out")) {
			LoginPage.open(this);
		}
	}
}
