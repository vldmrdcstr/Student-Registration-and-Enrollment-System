package sers.ui.parts;

import java.awt.BorderLayout;
import java.sql.SQLException;

import javax.swing.JPanel;

/** One page of a window with a menu. */
public abstract class MenuPage extends JPanel {

	protected MenuPage() {
		super(new BorderLayout(20, 20));
		setOpaque(false);
	}

	/** Reads everything from the database again. Runs every time the page is opened. */
	public abstract void refresh() throws SQLException;

	/** The words at the top, or null for the page's name in the menu. */
	public String title() {
		return null;
	}

	/** Asks before something that is not saved gets lost. */
	public boolean mayLeave() {
		return true;
	}

	/** Called when the window becomes small or big. */
	public void fit(boolean compact) {
	}

	/** Puts the cursor in the page's search box, if it has one. */
	public void find() {
	}
}
