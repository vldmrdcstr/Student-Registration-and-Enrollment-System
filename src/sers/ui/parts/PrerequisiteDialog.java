package sers.ui.parts;

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import sers.model.Course;
import sers.service.PrerequisiteService;

/** Where the administrator ticks the courses that must be passed before another one. */
public final class PrerequisiteDialog {

	private PrerequisiteDialog() {
	}

	/** Returns true if the administrator saved. */
	public static boolean show(Component parent, Course course) throws SQLException {
		List<Course> candidates = PrerequisiteService.candidates(course);
		if (candidates.isEmpty()) {
			JOptionPane.showMessageDialog(parent, course.code() + " is offered in the first semester of the program, "
					+ "so no course can come before it.");
			return false;
		}
		List<String> needs = PrerequisiteService.all().getOrDefault(course.program(), Map.of()).getOrDefault(course.code(), List.of());
		List<JCheckBox> boxes = new ArrayList<>();
		JPanel list = new JPanel(new GridLayout(0, 1));
		for (Course candidate : candidates) {
			JCheckBox box = new JCheckBox(candidate.code() + "  " + candidate.name() + "  (" + candidate.yearLevel() + ")",
					needs.contains(candidate.code()));
			box.setActionCommand(candidate.code());
			boxes.add(box);
			list.add(box);
		}
		JScrollPane scroll = new JScrollPane(list);
		scroll.setPreferredSize(new Dimension(520, 320));
		scroll.getVerticalScrollBar().setUnitIncrement(20);
		JPanel panel = new JPanel(new BorderLayout(0, 10));
		panel.add(new JLabel("Students must pass the ticked courses before " + course.code() + " " + course.name() + ":"), BorderLayout.NORTH);
		panel.add(scroll, BorderLayout.CENTER);
		if (JOptionPane.showConfirmDialog(parent, panel, "Prerequisites", JOptionPane.OK_CANCEL_OPTION,
				JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) {
			return false;
		}
		PrerequisiteService.save(course, boxes.stream().filter(JCheckBox::isSelected).map(JCheckBox::getActionCommand).toList());
		return true;
	}
}
