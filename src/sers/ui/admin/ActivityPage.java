package sers.ui.admin;

import java.sql.SQLException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;

import sers.model.Activity;
import sers.service.ActivityLog;
import sers.ui.look.Choice;
import sers.ui.look.Details;
import sers.ui.look.FlatButton;
import sers.ui.look.FlatButton.Kind;
import sers.ui.parts.ListPage;

/** Who changed what, newest first. It can only be read. */
final class ActivityPage extends ListPage<Activity> {

	private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH),
			TIME = DateTimeFormatter.ofPattern("h:mm a", Locale.ENGLISH);
	private static final String TODAY = "Today", WEEK = "Last 7 days", MONTH = "Last 30 days";

	/** Shows the date, and sorts by when it happened instead of by the name of the month. */
	private record Day(long order, LocalDateTime time) implements Comparable<Day> {
		@Override
		public int compareTo(Day other) {
			return Long.compare(order, other.order);
		}

		@Override
		public String toString() {
			return DATE.format(time);
		}
	}

	private final Choice<String> kind, role, time;

	ActivityPage(AdminWindow window) {
		this(window, filter("Everything", Activity.KINDS, k -> k), filter("Everybody", Activity.ROLES, ActivityPage::people),
				filter("Any time", List.of(TODAY, WEEK, MONTH), t -> t));
	}

	private ActivityPage(AdminWindow window, Choice<String> kind, Choice<String> role, Choice<String> time) {
		super(window, Activity::id, "Search by person, course or action", "Nothing is recorded yet",
				"From now on, every change to a grade, student, payment, course, account or setting shows up here.", List.of(kind, role, time));
		this.kind = kind;
		this.role = role;
		this.time = time;
		list.twoLines("When", 18, a -> new Day(a.id(), a.time()), a -> TIME.format(a.time()))
				.twoLines("Who", 19, Activity::who, Activity::role)
				.twoLines("What", 25, Activity::action, Activity::firstDetail)
				.twoLines("About", 19, Activity::about, Activity::code)
				.alsoSearch(a -> a.account() + "\n" + a.details());
	}

	private static String people(String role) {
		return role.equals(Activity.ADMINISTRATOR) ? role : role + "s";
	}

	@Override
	protected List<Activity> load() throws SQLException {
		String chosen = chosen(time);
		LocalDate today = LocalDate.now();
		return ActivityLog.list(chosen(kind), chosen(role), chosen == null ? null
				: today.minusDays(chosen.equals(MONTH) ? 29 : chosen.equals(WEEK) ? 6 : 0));
	}

	@Override
	protected void describe(Activity a, Details to) {
		to.title(a.action(), DATE.format(a.time()) + ", " + TIME.format(a.time()))
				.row("Who", a.who()).row("Account", a.role() + ", " + a.account());
		if (!a.code().equals(a.account())) {
			to.row("About", a.about() + (a.code().isEmpty() ? "" : " (" + a.code() + ")"));
		}
		if (!a.details().isEmpty()) {
			to.heading("Details");
			for (String line : a.details().split("\n")) {
				int colon = line.indexOf(": ");
				to.row(line.substring(0, colon), line.substring(colon + 2));
			}
		}
		if (!a.code().isEmpty() && !search.getText().equals(a.code())) {
			to.link(new FlatButton("Find everything with " + a.code(), Kind.LINK, () -> search.setText(a.code())));
		}
	}
}
