package sers.ui.parts;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Rectangle;
import java.awt.event.MouseEvent;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

import javax.swing.JPanel;
import javax.swing.ToolTipManager;

import sers.model.Course;
import sers.model.TimeSlot;
import sers.ui.look.Para;
import sers.ui.look.Theme;

/** A timetable: one column for each day, and the classes as blocks in it. */
public final class Week extends JPanel {

	private static final List<String> DAYS = List.of("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday");
	private static final int HEAD = 34, HOUR = 62, HOURS_WIDTH = 54, GAP = 3;
	private static final int NOTE = 600; // width of the notes, until the window says how wide they really are

	/** Classes at the same time share the width of the day: this one is number "lane" of "lanes". */
	private record Block(Course course, TimeSlot slot, int day, int lane, int lanes) {
	}

	private final List<Block> blocks = new ArrayList<>();
	private final List<Course> unplaced = new ArrayList<>();
	private int days = 5; // the weekend is only shown if there are classes on it
	private int first = 8, last = 12; // the hours on the left

	public Week(List<Course> courses) {
		super(null);
		setOpaque(false);
		Map<Integer, List<Course>> byDay = new TreeMap<>();
		for (Course course : courses) {
			int day = course.day() == null ? -1 : DAYS.indexOf(course.day().trim());
			if (day < 0 || course.timeSlot() == null) {
				unplaced.add(course);
			} else {
				byDay.computeIfAbsent(day, d -> new ArrayList<>()).add(course);
			}
		}
		byDay.forEach(this::place);
		if (!blocks.isEmpty()) {
			first = blocks.stream().mapToInt(b -> b.slot().start().getHour()).min().getAsInt();
			last = blocks.stream().mapToInt(b -> (minutes(b.slot().end()) + 59) / 60).max().getAsInt();
			days = Math.max(5, blocks.stream().mapToInt(b -> b.day() + 1).max().getAsInt());
		}
		getAccessibleContext().setAccessibleName("Your classes each week");
		getAccessibleContext().setAccessibleDescription(blocks.stream().map(Week::describe).collect(Collectors.joining("; ")));
		ToolTipManager.sharedInstance().registerComponent(this);
	}

	/** Puts the classes of one day into as few lanes as possible. Classes that touch no other one get the whole width. */
	private void place(int day, List<Course> courses) {
		courses.sort(Comparator.comparing((Course c) -> c.timeSlot().start()).thenComparing(Course::code));
		List<Course> group = new ArrayList<>(); // classes that overlap, directly or through another one
		LocalTime end = LocalTime.MIN;
		for (Course course : courses) {
			if (!group.isEmpty() && !course.timeSlot().start().isBefore(end)) {
				placeGroup(day, group);
				group.clear();
				end = LocalTime.MIN;
			}
			group.add(course);
			end = course.timeSlot().end().isAfter(end) ? course.timeSlot().end() : end;
		}
		placeGroup(day, group);
	}

	private void placeGroup(int day, List<Course> group) {
		List<LocalTime> lanes = new ArrayList<>(); // when each lane is free again
		int[] lane = new int[group.size()];
		for (int i = 0; i < lane.length; i++) {
			TimeSlot slot = group.get(i).timeSlot();
			while (lane[i] < lanes.size() && slot.start().isBefore(lanes.get(lane[i]))) {
				lane[i]++;
			}
			if (lane[i] == lanes.size()) {
				lanes.add(slot.end());
			} else {
				lanes.set(lane[i], slot.end());
			}
		}
		for (int i = 0; i < lane.length; i++) {
			blocks.add(new Block(group.get(i), group.get(i).timeSlot(), day, lane[i], lanes.size()));
		}
	}

	/** Classes that share a box with another one, in full because their boxes are narrow. Empty if there are none. */
	private String sameTime() {
		return blocks.stream().filter(b -> b.lanes() > 1).map(b -> b.course().name() + " (" + DAYS.get(b.day()) + ", " + shortTime(b.slot())
				+ ", " + b.course().room() + ")").collect(Collectors.joining(", "));
	}

	/** Adds what the timetable cannot show well. "whom" can fix it, such as "the registrar". */
	public void addNotes(JPanel parts, String whom) {
		if (!sameTime().isEmpty()) {
			parts.add(new Para("Some of your classes are at the same time: " + sameTime() + ". Please ask " + whom + " what to do.", NOTE,
					Theme.text(14), Theme.BAD));
		}
		if (!unplaced.isEmpty()) {
			parts.add(new Para("Without a day and time yet: " + unplaced.stream().map(c -> c.code() + " " + c.name())
					.collect(Collectors.joining(", ")) + ".", NOTE, Theme.text(14), Theme.MUTED));
		}
	}

	public boolean isEmpty() {
		return blocks.isEmpty();
	}

	private static int minutes(LocalTime time) {
		return time.getHour() * 60 + time.getMinute();
	}

	private static String describe(Block b) {
		return b.course().code() + " " + b.course().name() + ", " + DAYS.get(b.day()) + " " + b.slot().time() + ", "
				+ b.course().room() + ", " + b.course().instructor();
	}

	/** "8 to 10 AM" or "10 AM to 1:30 PM" */
	static String shortTime(TimeSlot slot) {
		String half = half(slot.start()).equals(half(slot.end())) ? "" : " " + half(slot.start());
		return hour(slot.start()) + half + " to " + hour(slot.end()) + " " + half(slot.end());
	}

	private static String half(LocalTime time) {
		return time.getHour() < 12 ? "AM" : "PM";
	}

	private static String hour(LocalTime time) {
		int hour = (time.getHour() + 11) % 12 + 1;
		return time.getMinute() == 0 ? String.valueOf(hour) : String.format("%d:%02d", hour, time.getMinute());
	}

	@Override
	public Dimension getPreferredSize() {
		return new Dimension(HOURS_WIDTH + days * 100, HEAD + (last - first) * HOUR + 1);
	}

	private Rectangle bounds(Block b) {
		double day = (getWidth() - HOURS_WIDTH) / (double) days;
		double lane = (day - 2 * GAP) / b.lanes();
		int x = (int) Math.round(HOURS_WIDTH + b.day() * day + GAP + b.lane() * lane);
		int right = (int) Math.round(HOURS_WIDTH + b.day() * day + GAP + (b.lane() + 1) * lane);
		int y = HEAD + (minutes(b.slot().start()) - first * 60) * HOUR / 60 + 2;
		int bottom = HEAD + (minutes(b.slot().end()) - first * 60) * HOUR / 60 - 1;
		return new Rectangle(x, y, right - x - (b.lane() + 1 < b.lanes() ? 2 : 0), bottom - y);
	}

	@Override
	public String getToolTipText(MouseEvent e) {
		return blocks.stream().filter(b -> bounds(b).contains(e.getPoint())).map(Week::describe).findFirst().orElse(null);
	}

	@Override
	protected void paintComponent(Graphics g) {
		Graphics2D g2 = Theme.smooth(g);
		double day = (getWidth() - HOURS_WIDTH) / (double) days;
		g2.setFont(Theme.strong(14));
		FontMetrics fm = g2.getFontMetrics();
		g2.setColor(Theme.TEXT);
		for (int i = 0; i < days; i++) {
			String name = fm.stringWidth(DAYS.get(i)) > day - 6 ? DAYS.get(i).substring(0, 3) : DAYS.get(i);
			g2.drawString(name, (int) (HOURS_WIDTH + i * day + (day - fm.stringWidth(name)) / 2), 18);
		}
		g2.setFont(Theme.text(12));
		for (int hour = first; hour <= last; hour++) {
			int y = HEAD + (hour - first) * HOUR;
			g2.setColor(Theme.SOFT_LINE);
			g2.fillRect(0, y, getWidth(), 1);
			if (hour < last) {
				g2.setColor(Theme.MUTED);
				g2.drawString(hour(LocalTime.of(hour, 0)) + " " + half(LocalTime.of(hour, 0)), 0, y + 16);
			}
		}
		blocks.forEach(b -> paint(g2, b));
		g2.dispose();
	}

	private void paint(Graphics2D g2, Block b) {
		Rectangle box = bounds(b);
		g2.setColor(Theme.CHOSEN);
		g2.fillRoundRect(box.x, box.y, box.width, box.height, 10, 10);
		g2.setColor(Theme.GOLD);
		g2.fillRoundRect(box.x, box.y, 4, box.height, 4, 4);
		if (box.width < 70) { // next to another class: only the code fits, such as "BSIT" and "101"
			Graphics2D narrow = (Graphics2D) g2.create();
			narrow.clipRect(box.x, box.y, box.width, box.height);
			write(narrow, List.of(b.course().code().split("(?<=\\D)(?=\\d)")), Theme.strong(12), Theme.TEXT, box.x + 8, box.y + 5);
			narrow.dispose();
			return;
		}
		boolean small = box.width < 130;
		int width = box.width - 18;
		Font strong = Theme.strong(small ? 13 : 14), plain = Theme.text(small ? 12 : 13);
		List<String> time = Theme.wrap(shortTime(b.slot()), g2.getFontMetrics(plain), width);
		List<String> room = Theme.wrap(b.course().room(), g2.getFontMetrics(plain), width);
		int nameHeight = g2.getFontMetrics(strong).getHeight(), plainHeight = g2.getFontMetrics(plain).getHeight();
		int left = box.height - 10 - (time.size() + room.size()) * plainHeight;
		List<String> name = Theme.wrap(b.course().name(), g2.getFontMetrics(strong), width);
		if (name.size() * nameHeight > left) { // the name is in the tip too, so it can be shorter here
			int lines = Math.max(1, left / nameHeight);
			String rest = String.join(" ", name.subList(lines - 1, name.size()));
			name = new ArrayList<>(name.subList(0, lines - 1));
			name.add(Theme.clip(rest, g2.getFontMetrics(strong), width));
		}
		Graphics2D inside = (Graphics2D) g2.create();
		inside.clipRect(box.x, box.y, box.width, box.height);
		int y = write(inside, name, strong, Theme.TEXT, box.x + 11, box.y + 5);
		y = write(inside, time, plain, Theme.DARK, box.x + 11, y);
		write(inside, room, plain, Theme.DARK, box.x + 11, y);
		inside.dispose();
	}

	private static int write(Graphics2D g2, List<String> lines, Font font, Color color, int x, int y) {
		FontMetrics fm = g2.getFontMetrics(font);
		g2.setFont(font);
		g2.setColor(color);
		int at = y;
		for (String line : lines) {
			g2.drawString(line, x, at + fm.getAscent());
			at += fm.getHeight();
		}
		return at;
	}
}
