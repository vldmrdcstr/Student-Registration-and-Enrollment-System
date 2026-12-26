package sers.ui.look;

import java.awt.CardLayout;

import javax.swing.Box;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** A card with a list in it, or a friendly message when there is nothing to list. */
public final class ListCard extends Card {

	private final CardLayout cards;
	private final ListTable<?> list;
	private final JLabel title = Theme.heading("");
	private final JLabel hint = Theme.label("", Theme.text(15), Theme.MUTED);
	private final FlatButton showAll;
	private final String nothing, nothingHint;

	/** The first two texts are for an empty list. showEverything clears the search and the filters. */
	public ListCard(ListTable<?> list, String nothing, String nothingHint, Runnable showEverything) {
		super(new CardLayout());
		this.cards = (CardLayout) getLayout();
		this.list = list;
		this.nothing = nothing;
		this.nothingHint = nothingHint;
		showAll = new FlatButton("Show all", FlatButton.Kind.PLAIN, showEverything);
		title.setHorizontalAlignment(SwingConstants.CENTER);
		hint.setHorizontalAlignment(SwingConstants.CENTER);
		JPanel button = new JPanel();
		button.setOpaque(false);
		button.add(showAll);
		JPanel message = Stack.down(8, Box.createVerticalStrut(48), title, hint, button);
		add(Scroll.of(list), "list");
		add(message, "message");
	}

	/** Call after the list changed. "narrowed" is true while a search or a filter hides something. */
	public void update(boolean narrowed) {
		boolean empty = list.getRowCount() == 0;
		title.setText(narrowed ? "Nothing matches" : nothing);
		hint.setText(narrowed ? "Try another search, or show everything again." : nothingHint);
		showAll.setVisible(narrowed);
		cards.show(this, empty ? "message" : "list");
	}
}
