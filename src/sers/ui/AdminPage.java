package sers.ui;

import sers.data.Database;
import sers.service.Fees;
import sers.service.Mailer;
import sers.ui.parts.ApplicantSummary;
import sers.ui.parts.RoundedButton;
import sers.ui.parts.RoundedPanel;
import sers.ui.parts.Tables;
import sers.util.Checks;
import sers.util.Names;

import java.awt.EventQueue;
import java.util.Map;
import java.util.List;
import java.util.HashMap;
import java.util.Arrays;
import java.util.ArrayList;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import java.awt.Color;
import java.awt.Cursor;

import javax.swing.JLabel;
import javax.swing.JOptionPane;

import java.awt.Font;
import javax.swing.SwingConstants;
import javax.swing.ImageIcon;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.SQLException;
import java.awt.Toolkit;
import javax.swing.JLayeredPane;
import java.awt.CardLayout;
import javax.swing.JSeparator;
import javax.swing.JTextArea;
import javax.swing.JTable;
import javax.swing.JScrollPane;
import javax.swing.table.DefaultTableModel;


import javax.swing.border.EtchedBorder;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.JComboBox;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JTextField;
import javax.swing.JTextPane;
import javax.swing.ListSelectionModel;

import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;

public class AdminPage extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private JTable tableES;
	private JTextField textField;
	private JTable tableCM;
	private JTable tableAR;
	private JTable tableDR;
	private JTextField textField_1;
	private JTable tableIS;
	private JTextField tfCourseCode;
	private JTextField tfCourseName;
	private JTextField tfInstructor;
	private JTextField tfAddTime;
	private JTextField tfAddRoom;
	private JTable tableISE;
	private JTextField tfFees;
	private JTextField tfUpRoom;
	private JTextField tfUpTime;
	private JTextField tfUpInstructor;
	private JTextField tfUpCourseCode;
	private JTextField tfUpCourseName;
	private JTextField tfUpFees;
	private JTextField tfCourseID;
	JLayeredPane layeredPane;
	JLabel lblHome, lblES, lblCM, lblAR, lblDR, lblEIS;
	JPanel panel_4, panel_5, panel_6, panel_7, panel_8, panel_9, panel_6_1, panel_6_2, panel_7_1, panel_9_1;
	JPanel panelBar, panelBar2, panelBar3, panelBar4, panelBar5, panelBar6;
	JComboBox<Object> cbProgram_1_1, cbYrLvl_1, cbSemester, cbType, cbProgram_1, cbYrLvl_3, cbSemester2, cbAddProgram, cbAddSemester, cbAddYearlvl,
					  cbAddUnits, cbAddDOW, cbUpProgram, cbUpYearlvl, cbUpSemester, cbUpUnits, cbUpDOW, cbProgram, cbYrLvl, cbSemester3, cbDashboardSemester,
					  cbProgram3, cbYrLvl3, cbSemester4;
	JLabel lblNoOfCoursesValue;
	JTextPane textPane;
	JLabel lblTotalIT, lblTotalCS, lblTotalCpE, lblTot1, lblTot2, lblTot3, lblTot4, lblStudID, lblProgram, lblYearlvl, lblSemester;
	String irregProgram, irregSemester, irregStudID;
	int irregApplicantIDInt;

	
	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					AdminPage frame = new AdminPage();
					frame.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	
	public void switchPanel(JPanel panel) {
		layeredPane.removeAll();
		layeredPane.add(panel);
		layeredPane.repaint();
		layeredPane.revalidate();
	}

	private void say(String message) {
		JOptionPane.showMessageDialog(this, message);
	}

	/** Adds "AND column = ?" unless the box still shows its first item, which means "all". */
	private static void addFilter(StringBuilder sql, List<Object> params, String column, JComboBox<Object> box) {
		if (box.getSelectedIndex() > 0) {
			sql.append(" AND ").append(column).append(" = ?");
			params.add(box.getSelectedItem());
		}
	}

	public void dashboardMetrics() {
		StringBuilder sql = new StringBuilder("SELECT "
				+ "COUNT(*) FILTER (WHERE program = 'Bachelor of Science in Information Technology') AS it, "
				+ "COUNT(*) FILTER (WHERE program = 'Bachelor of Science in Computer Science') AS cs, "
				+ "COUNT(*) FILTER (WHERE program = 'Bachelor of Science in Computer Engineering') AS cpe, "
				+ "COUNT(*) FILTER (WHERE regStatus = 'Enrolled' AND yearlvl LIKE '1st Year%') AS first, "
				+ "COUNT(*) FILTER (WHERE regStatus = 'Enrolled' AND yearlvl LIKE '2nd Year%') AS second, "
				+ "COUNT(*) FILTER (WHERE regStatus = 'Enrolled' AND yearlvl LIKE '3rd Year%') AS third, "
				+ "COUNT(*) FILTER (WHERE regStatus = 'Enrolled' AND yearlvl LIKE '4th Year%') AS fourth "
				+ "FROM Applicants WHERE 1 = 1");
		List<Object> params = new ArrayList<>();
		addFilter(sql, params, "semester", cbDashboardSemester);
		try {
			Database.query(sql.toString(), rs -> {
				rs.next();
				lblTotalIT.setText(rs.getString("it"));
				lblTotalCS.setText(rs.getString("cs"));
				lblTotalCpE.setText(rs.getString("cpe"));
				lblTot1.setText(rs.getString("first"));
				lblTot2.setText(rs.getString("second"));
				lblTot3.setText(rs.getString("third"));
				lblTot4.setText(rs.getString("fourth"));
				return null;
			}, params.toArray());
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Applicant Requests: everyone still waiting for a decision. */
	public void loadAR() {
		StringBuilder sql = new StringBuilder("SELECT applicantID, " + Names.SQL_LAST_FIRST + " AS fullname, "
				+ "program, yearlvl, semester, type, inpayment FROM Applicants WHERE regStatus = 'Pending'");
		List<Object> params = new ArrayList<>();
		addFilter(sql, params, "program", cbProgram_1_1);
		addFilter(sql, params, "yearlvl", cbYrLvl_1);
		addFilter(sql, params, "semester", cbSemester);
		addFilter(sql, params, "type", cbType);
		sql.append(" ORDER BY applicantID");
		try {
			Tables.fill(tableAR, sql.toString(), params,
					"fullname", "program", "yearlvl", "semester", "type", "inpayment", "applicantID");
			Tables.hide(tableAR, 6);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Course Management: every course. */
	public void loadCM() {
		StringBuilder sql = new StringBuilder("SELECT courseCode, courseName, semester, yearlvl, instructor, units, "
				+ "CONCAT(dow, ' - (', time, ' ', room, ')') AS schedule, fees, dow, time, room, courseID, program "
				+ "FROM Courses WHERE 1 = 1");
		List<Object> params = new ArrayList<>();
		addFilter(sql, params, "program", cbProgram_1);
		addFilter(sql, params, "semester", cbSemester2);
		addFilter(sql, params, "yearlvl", cbYrLvl_3);
		sql.append(" ORDER BY courseID");
		try {
			Tables.fill(tableCM, sql.toString(), params, "courseCode", "courseName", "semester", "yearlvl", "instructor",
					"units", "schedule", "fees", "dow", "time", "room", "courseID", "program");
			Tables.hide(tableCM, 8, 9, 10, 11, 12);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Enrolled Students. */
	public void loadES() {
		StringBuilder sql = new StringBuilder("SELECT program, studID, " + Names.SQL_LAST_FIRST + " AS fullname, "
				+ "yearlvl, semester, type FROM Applicants WHERE regStatus = 'Enrolled'");
		List<Object> params = new ArrayList<>();
		addFilter(sql, params, "semester", cbSemester3);
		addFilter(sql, params, "program", cbProgram);
		addFilter(sql, params, "yearlvl", cbYrLvl);
		sql.append(" ORDER BY studID");
		try {
			Tables.fill(tableES, sql.toString(), params, "program", "studID", "fullname", "yearlvl", "semester", "type");
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Irregular Students who were accepted and now need courses. */
	public void loadIS() {
		StringBuilder sql = new StringBuilder("SELECT studID, " + Names.SQL_LAST_FIRST + " AS fullname, program, semester, "
				+ "yearlvl, applicantID FROM Applicants WHERE type = 'Irregular' AND regStatus = 'Course Pending'");
		List<Object> params = new ArrayList<>();
		addFilter(sql, params, "program", cbProgram3);
		addFilter(sql, params, "yearlvl", cbYrLvl3);
		addFilter(sql, params, "semester", cbSemester4);
		sql.append(" ORDER BY applicantID");
		try {
			Tables.fill(tableIS, sql.toString(), params, "studID", "fullname", "program", "semester", "yearlvl", "applicantID");
			Tables.hide(tableIS, 5);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Courses the selected irregular student can take. */
	public void loadISE() {
		try {
			Tables.fill(tableISE, "SELECT courseCode, courseName, yearlvl, instructor, "
					+ "CONCAT(dow, ' - (', time, ' ', room, ')') AS schedule, courseID FROM Courses "
					+ "WHERE program = ? AND semester = ? ORDER BY yearlvl, courseID",
					Arrays.asList(irregProgram, irregSemester),
					"courseCode", "courseName", "yearlvl", "instructor", "schedule", "courseID");
			Tables.hide(tableISE, 5);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Drop Requests. */
	public void loadDR() {
		try {
			Tables.fill(tableDR, "SELECT a.studID, " + Names.SQL_LAST_FIRST + " AS fullname, c.courseCode, c.courseName, "
					+ "c.yearlvl, c.semester, ac.dropreason, ac.applicant_courseID FROM Courses AS c "
					+ "JOIN Applicant_Courses AS ac ON c.courseID = ac.courseID "
					+ "JOIN Applicants AS a ON ac.applicantID = a.applicantID "
					+ "WHERE ac.courseStatus = 'Drop Request' ORDER BY ac.applicant_courseID", List.of(),
					"studID", "fullname", "courseCode", "courseName", "yearlvl", "semester", "dropreason", "applicant_courseID");
			tableDR.getColumnModel().getColumn(6).setPreferredWidth(200);
			tableDR.getColumnModel().getColumn(6).setMaxWidth(250);
			Tables.hide(tableDR, 7);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	private void viewApplicant() {
		if (!Tables.hasSelection(tableAR)) {
			say("Please select a student first.");
			return;
		}
		try {
			Map<String, String> details = Database.query("SELECT * FROM Applicants WHERE applicantID = ?", rs -> {
				Map<String, String> row = new HashMap<>();
				if (rs.next()) {
					for (int i = 1; i <= rs.getMetaData().getColumnCount(); i++) {
						row.put(rs.getMetaData().getColumnName(i), rs.getString(i));
					}
				}
				return row;
			}, Integer.valueOf(Tables.selected(tableAR, 6)));
			textPane.setText(ApplicantSummary.toHtml(details, 20));
			textPane.setCaretPosition(0);
			switchPanel(panel_7_1);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Accepts or rejects the selected applicant and emails them the result. */
	private void decideApplication(boolean accept) {
		if (!Tables.hasSelection(tableAR)) {
			say("Please select a student first.");
			return;
		}
		int applicantID = Integer.parseInt(Tables.selected(tableAR, 6));
		boolean regular = Tables.selected(tableAR, 4).equals("Regular");
		String newStatus = !accept ? "Rejected" : regular ? "Enrolled" : "Course Pending";
		try {
			int changed = Database.update("UPDATE Applicants SET regStatus = ? WHERE applicantID = ? AND regStatus = 'Pending'",
					newStatus, applicantID);
			loadAR();
			loadES();
			loadIS();
			dashboardMetrics();
			if (changed == 0) {
				say("This application was already decided.");
				return;
			}
			String[] student = Database.query("SELECT fname, mname, lname, email FROM Applicants WHERE applicantID = ?", rs -> {
				rs.next();
				return new String[] { Names.firstLast(rs.getString(1), rs.getString(2), rs.getString(3)), rs.getString(4) };
			}, applicantID);
			if (accept) {
				Mailer.sendInBackground(student[1], "Congratulations on Your Acceptance to Frances University!",
						"Dear " + student[0] + ", \n"
						+ "Congratulations! We are excited to inform you that you have been accepted to Frances University. We are thrilled to welcome you to our community and look forward to seeing you thrive in your academic journey.\n\n"
						+ "If you have any questions or need assistance, feel free to reach out. We can't wait to have you with us!\n\n"
						+ "Best regards,\n"
						+ "Frances University");
				say("Student Approved!");
			} else {
				Mailer.sendInBackground(student[1], "Update on Your Application to Frances University",
						"Dear " + student[0] + ",\n"
						+ "Thank you for your application to Frances University. After careful review, we regret to inform you that we are unable to offer you admission this year. "
						+ "We understand this news may be disappointing, but encourage you to keep pursuing your goals.\n\n"
						+ "If you have made any initial payment, please visit the cashier's office to process your refund.\n\n"
						+ "If you have any questions, please don't hesitate to contact us. We wish you the best in your future endeavors.\n\n"
						+ "Sincerely, \n"
						+ "Frances University");
				say("Student Rejected.");
			}
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	/** Fills the enrollment screen with the selected irregular student. */
	private void showIrregularStudent() {
		if (!Tables.hasSelection(tableIS)) {
			return;
		}
		irregStudID = Tables.selected(tableIS, 0);
		irregProgram = Tables.selected(tableIS, 2);
		irregSemester = Tables.selected(tableIS, 3);
		irregApplicantIDInt = Integer.parseInt(Tables.selected(tableIS, 5));

		lblStudID.setText("STUDENT ID: " + irregStudID);
		lblProgram.setText(irregProgram.toUpperCase());
		lblSemester.setText(irregSemester.toUpperCase());
		lblYearlvl.setText(Tables.selected(tableIS, 4).toUpperCase());
		countIrregularCourses();
	}

	private int countIrregularCourses() {
		int count = 0;
		try {
			count = Database.number("SELECT COUNT(*) FROM Applicant_Courses WHERE applicantID = ? AND courseStatus <> 'Dropped'",
					irregApplicantIDInt);
			lblNoOfCoursesValue.setText(String.valueOf(count));
		} catch (SQLException e) {
			Database.showError(this, e);
		}
		return count;
	}

	/** Adds the selected course to the irregular student, but never the same course twice. */
	private void enrollInCourse() {
		if (!Tables.hasSelection(tableISE)) {
			say("Please select a course first.");
			return;
		}
		int applicantID = irregApplicantIDInt;
		int courseID = Integer.parseInt(Tables.selected(tableISE, 5));
		try {
			boolean added = Database.inTransaction(con -> {
				Database.query(con, "SELECT 1 FROM Applicants WHERE applicantID = ? FOR UPDATE", rs -> rs.next(), applicantID);
				if (Database.update(con, "UPDATE Applicant_Courses SET courseStatus = 'Active', dropreason = NULL "
						+ "WHERE applicantID = ? AND courseID = ? AND courseStatus = 'Dropped'", applicantID, courseID) > 0) {
					return true;
				}
				return Database.update(con, "INSERT INTO Applicant_Courses (applicantID, courseID) SELECT ?, ? "
						+ "WHERE NOT EXISTS (SELECT 1 FROM Applicant_Courses WHERE applicantID = ? AND courseID = ?)",
						applicantID, courseID, applicantID, courseID) == 1;
			});
			countIrregularCourses();
			say(added ? "Course enrolled successfully." : "This student already has that course.");
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	private void finishIrregularEnrollment() {
		if (countIrregularCourses() == 0) {
			say("Please enroll the student in at least one course first.");
			return;
		}
		try {
			Database.update("UPDATE Applicants SET regStatus = 'Enrolled' WHERE studID = ?", irregStudID);
			loadES();
			loadIS();
			dashboardMetrics();
			say("Student Enrolled.");
			switchPanel(panel_9);
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	private void decideDropRequest(boolean approve) {
		if (!Tables.hasSelection(tableDR)) {
			say("Please select a request first.");
			return;
		}
		try {
			Database.update("UPDATE Applicant_Courses SET courseStatus = ? WHERE applicant_courseID = ? AND courseStatus = 'Drop Request'",
					approve ? "Dropped" : "Active", Integer.valueOf(Tables.selected(tableDR, 7)));
			loadDR();
			say(approve ? "Request approved." : "Request rejected.");
		} catch (SQLException e) {
			Database.showError(this, e);
		}
	}

	private void addCourse() {
		boolean saved = saveCourse("INSERT INTO Courses (program, courseCode, courseName, semester, yearlvl, instructor, dow, time, room, units, fees) "
				+ "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)", null,
				cbAddUnits, tfFees, cbAddProgram.getSelectedItem(), tfCourseCode.getText(), tfCourseName.getText(),
				cbAddSemester.getSelectedItem(), cbAddYearlvl.getSelectedItem(), tfInstructor.getText(),
				cbAddDOW.getSelectedItem(), tfAddTime.getText(), tfAddRoom.getText());
		if (saved) {
			for (JComboBox<?> box : List.of(cbAddProgram, cbAddSemester, cbAddYearlvl, cbAddUnits, cbAddDOW)) {
				box.setSelectedIndex(0);
			}
			for (JTextField field : List.of(tfCourseCode, tfCourseName, tfInstructor, tfFees, tfAddTime, tfAddRoom)) {
				field.setText("");
			}
			say("Course ADDED successfully.");
		}
	}

	private void updateCourse() {
		boolean saved = saveCourse("UPDATE Courses SET program = ?, courseCode = ?, courseName = ?, semester = ?, yearlvl = ?, "
				+ "instructor = ?, dow = ?, time = ?, room = ?, units = ?, fees = ? WHERE courseID = ?", Integer.valueOf(tfCourseID.getText()),
				cbUpUnits, tfUpFees, cbUpProgram.getSelectedItem(), tfUpCourseCode.getText(), tfUpCourseName.getText(),
				cbUpSemester.getSelectedItem(), cbUpYearlvl.getSelectedItem(), tfUpInstructor.getText(),
				cbUpDOW.getSelectedItem(), tfUpTime.getText(), tfUpRoom.getText());
		if (saved) {
			say("Course UPDATED successfully.");
		}
	}

	private boolean saveCourse(String sql, Integer courseID, JComboBox<Object> units, JTextField fees, Object... details) {
		List<Object> params = new ArrayList<>();
		for (Object detail : details) {
			String text = detail == null ? "" : detail.toString().trim();
			if (text.isEmpty()) {
				say("Please fill in every field.");
				return false;
			}
			params.add(text);
		}
		int unitCount = Checks.amount(String.valueOf(units.getSelectedItem()));
		int feeAmount = Checks.amount(fees.getText());
		if (unitCount < 1 || feeAmount < 0) {
			say("Please choose the number of units.");
			return false;
		}
		params.add(unitCount);
		params.add(feeAmount);
		if (courseID != null) {
			params.add(courseID);
		}
		try {
			Database.update(sql, params.toArray());
			loadCM();
			switchPanel(panel_6);
			return true;
		} catch (SQLException e) {
			Database.showError(this, e);
			return false;
		}
	}

	/**
	 * Create the frame.
	 */
	public AdminPage() {
		setIconImage(Toolkit.getDefaultToolkit().getImage(AdminPage.class.getResource("/images/logo.png")));
		setTitle("Frances University (Admin Dashboard)");
		setResizable(false);
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setBounds(350, 100, 1200, 800);
		contentPane = new JPanel();
		contentPane.setBackground(new Color(255, 237, 223));
		contentPane.setBorder(new EmptyBorder(5, 5, 5, 5));

		setContentPane(contentPane);
		contentPane.setLayout(null);
		
		JPanel panel = new JPanel();
		panel.setLayout(null);
		panel.setBackground(new Color(91, 44, 0));
		panel.setBounds(0, 0, 1184, 70);
		contentPane.add(panel);
		
		RoundedButton btnLogOut = new RoundedButton("Apply Now!");
		btnLogOut.setFont(new Font("Tahoma", Font.BOLD, 11));
		btnLogOut.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnLogOut.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnLogOut.setBackground(new Color(251, 220, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnLogOut.setBackground(new Color(250, 200, 0));
			}
		});
		btnLogOut.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				int backToLogin = JOptionPane.showConfirmDialog(null, "\n        Are you sure you want to logout?  \n ", "Logout", JOptionPane.YES_NO_OPTION,
						  JOptionPane.PLAIN_MESSAGE);
		
				if(backToLogin == JOptionPane.YES_OPTION) {
					
					dispose();
					LoginPage.main(null);
				} else {
					
					return;
				}
			}
		});
		btnLogOut.setText("Logout");
		btnLogOut.setForeground(new Color(102, 40, 0));
		btnLogOut.setBackground(new Color(250, 200, 0));
		btnLogOut.setBounds(1070, 23, 100, 23);
		panel.add(btnLogOut);
		
		JLabel lblGColleges = new JLabel("Frances University");
		lblGColleges.setHorizontalAlignment(SwingConstants.LEFT);
		lblGColleges.setForeground(Color.WHITE);
		lblGColleges.setFont(new Font("Book Antiqua", Font.PLAIN, 22));
		lblGColleges.setBounds(71, 6, 338, 37);
		panel.add(lblGColleges);
		
		JPanel panel_1 = new JPanel();
		panel_1.setBackground(new Color(251, 220, 0));
		panel_1.setBounds(0, 65, 1184, 5);
		panel.add(panel_1);
		
		JLabel lblNewLabel_3 = new JLabel("");
		lblNewLabel_3.setIcon(new ImageIcon(AdminPage.class.getResource("/images/logo-small.png")));
		lblNewLabel_3.setBounds(14, 6, 55, 55);
		panel.add(lblNewLabel_3);
		
		JLabel lblNewLabel_3_1 = new JLabel("Institute of Technology");
		lblNewLabel_3_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1.setForeground(Color.WHITE);
		lblNewLabel_3_1.setFont(new Font("Bahnschrift", Font.PLAIN, 13));
		lblNewLabel_3_1.setBounds(71, 37, 160, 25);
		panel.add(lblNewLabel_3_1);
		
		JPanel panel_2 = new JPanel();
		panel_2.setBackground(new Color(91, 44, 0));
		panel_2.setBounds(0, 741, 1184, 20);
		contentPane.add(panel_2);
		
		JPanel panel_3 = new JPanel();
		panel_3.setLayout(null);
		panel_3.setBackground(new Color(0, 0, 0, 150));
		panel_3.setBounds(0, 69, 160, 673);
		contentPane.add(panel_3);
		
		lblEIS = new JLabel("<html>Enroll Irregular<br>&nbsp&nbsp&nbsp&nbsp; Students</html>");
		lblEIS.setOpaque(true);
		lblEIS.setBackground(new Color(91, 44, 0));
		lblEIS.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblEIS.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(91, 44, 0));
				panelBar2.setBackground(new Color(91, 44, 0));
				panelBar3.setBackground(new Color(91, 44, 0));
				panelBar4.setBackground(new Color(91, 44, 0));
				panelBar5.setBackground(new Color(91, 44, 0));
				panelBar6.setBackground(new Color(251, 220, 0));
				switchPanel(panel_9);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblEIS.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblEIS.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblEIS.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
			}
		});
		lblEIS.setHorizontalAlignment(SwingConstants.CENTER);
		lblEIS.setForeground(Color.WHITE);
		lblEIS.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblEIS.setBounds(5, 365, 155, 45);
		panel_3.add(lblEIS);
		
		lblDR = new JLabel("Drop Requests");
		lblDR.setOpaque(true);
		lblDR.setBackground(new Color(91, 44, 0));
		lblDR.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblDR.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(91, 44, 0));
				panelBar2.setBackground(new Color(91, 44, 0));
				panelBar3.setBackground(new Color(91, 44, 0));
				panelBar4.setBackground(new Color(91, 44, 0));
				panelBar5.setBackground(new Color(251, 220, 0));
				panelBar6.setBackground(new Color(91, 44, 0));
				loadDR();
				switchPanel(panel_8);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblDR.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblDR.setFont(new Font("Book Antiqua", Font.PLAIN, 16));

			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblDR.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
			}
		});
		lblDR.setHorizontalAlignment(SwingConstants.CENTER);
		lblDR.setForeground(Color.WHITE);
		lblDR.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblDR.setBounds(5, 421, 155, 45);
		panel_3.add(lblDR);
		
		lblES = new JLabel("Enrolled Students");
		lblES.setOpaque(true);
		lblES.setBackground(new Color(91, 44, 0));
		lblES.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblES.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(91, 44, 0));
				panelBar2.setBackground(new Color(251, 220, 0));
				panelBar3.setBackground(new Color(91, 44, 0));
				panelBar4.setBackground(new Color(91, 44, 0));
				panelBar5.setBackground(new Color(91, 44, 0));
				panelBar6.setBackground(new Color(91, 44, 0));
				
				switchPanel(panel_5);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblES.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblES.setFont(new Font("Book Antiqua", Font.PLAIN, 16));

			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblES.setFont(new Font("Book Antiqua", Font.PLAIN, 15));

			}
		});
		lblES.setHorizontalAlignment(SwingConstants.CENTER);
		lblES.setForeground(Color.WHITE);
		lblES.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblES.setBounds(5, 309, 155, 45);
		panel_3.add(lblES);
		
		lblAR = new JLabel("Applicant Requests");
		lblAR.setOpaque(true);
		lblAR.setBackground(new Color(91, 44, 0));
		lblAR.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblAR.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(91, 44, 0));
				panelBar2.setBackground(new Color(91, 44, 0));
				panelBar3.setBackground(new Color(91, 44, 0));
				panelBar4.setBackground(new Color(251, 220, 0));
				panelBar5.setBackground(new Color(91, 44, 0));
				panelBar6.setBackground(new Color(91, 44, 0));
				loadAR();
				switchPanel(panel_7);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblAR.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblAR.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblAR.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
			}
		});
		lblAR.setHorizontalAlignment(SwingConstants.CENTER);
		lblAR.setForeground(Color.WHITE);
		lblAR.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblAR.setBounds(5, 197, 155, 45);
		panel_3.add(lblAR);
		
		lblHome = new JLabel("Home");
		lblHome.setOpaque(true);
		lblHome.setBackground(new Color(91, 44, 0));
		lblHome.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblHome.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(251, 220, 0));
				panelBar2.setBackground(new Color(91, 44, 0));
				panelBar3.setBackground(new Color(91, 44, 0));
				panelBar4.setBackground(new Color(91, 44, 0));
				panelBar5.setBackground(new Color(91, 44, 0));
				panelBar6.setBackground(new Color(91, 44, 0));


				switchPanel(panel_4);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblHome.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblHome.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblHome.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
			}
		});
		lblHome.setHorizontalAlignment(SwingConstants.CENTER);
		lblHome.setForeground(Color.WHITE);
		lblHome.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblHome.setBounds(5, 141, 155, 45);
		panel_3.add(lblHome);
		
		lblCM = new JLabel("Courses");
		lblCM.setOpaque(true);
		lblCM.setBackground(new Color(91, 44, 0));
		lblCM.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				lblCM.setBackground(new Color(91, 44, 0));
				panelBar.setBackground(new Color(91, 44, 0));
				panelBar2.setBackground(new Color(91, 44, 0));
				panelBar3.setBackground(new Color(251, 220, 0));
				panelBar4.setBackground(new Color(91, 44, 0));
				panelBar5.setBackground(new Color(91, 44, 0));
				panelBar6.setBackground(new Color(91, 44, 0));
				switchPanel(panel_6);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblCM.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblCM.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblCM.setFont(new Font("Book Antiqua", Font.PLAIN, 15));

			}
		});
		lblCM.setHorizontalAlignment(SwingConstants.CENTER);
		lblCM.setForeground(Color.WHITE);
		lblCM.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblCM.setBounds(5, 253, 155, 45);
		panel_3.add(lblCM);
		
		JLabel lblNewLabel = new JLabel("ADMINISTRATOR");
		lblNewLabel.setBackground(new Color(255, 255, 255));
		lblNewLabel.setForeground(new Color(255, 255, 255));
		lblNewLabel.setFont(new Font("Bookman Old Style", Font.BOLD, 12));
		lblNewLabel.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel.setBounds(0, 0, 160, 50);
		panel_3.add(lblNewLabel);
		
		panelBar = new JPanel();
		panelBar.setBounds(0, 141, 5, 45);
		panel_3.add(panelBar);
		panelBar.setBackground(new Color(251, 220, 0));
		
		panelBar2 = new JPanel();
		panelBar2.setBackground(new Color(91, 44, 0));
		panelBar2.setBounds(0, 309, 5, 45);
		panel_3.add(panelBar2);
		
		panelBar3 = new JPanel();
		panelBar3.setBackground(new Color(91, 44, 0));
		panelBar3.setBounds(0, 253, 5, 45);
		panel_3.add(panelBar3);

		
		panelBar4 = new JPanel();
		panelBar4.setBackground(new Color(91, 44, 0));
		panelBar4.setBounds(0, 197, 5, 45);
		panel_3.add(panelBar4);

		
		panelBar5 = new JPanel();
		panelBar5.setBackground(new Color(91, 44, 0));
		panelBar5.setBounds(0, 421, 5, 45);
		panel_3.add(panelBar5);
		
		panelBar6 = new JPanel();
		panelBar6.setBackground(new Color(91, 44, 0));
		panelBar6.setBounds(0, 365, 5, 45);
		panel_3.add(panelBar6);
		
		layeredPane = new JLayeredPane();
		layeredPane.setBounds(159, 70, 1025, 672);
		contentPane.add(layeredPane);
		layeredPane.setLayout(new CardLayout(0, 0));
		
		panel_4 = new JPanel();
		panel_4.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4, "name_143613760111400");
		panel_4.setLayout(null);
		
		JLabel dashmetrics_lbl = new JLabel("DASHBOARD METRICS");
		dashmetrics_lbl.setBackground(new Color(255, 255, 255));
		dashmetrics_lbl.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl.setBounds(10, 11, 1005, 30);
		panel_4.add(dashmetrics_lbl);
		
		JSeparator separator = new JSeparator();
		separator.setForeground(new Color(91, 44, 0));
		separator.setBounds(20, 52, 984, 10);
		panel_4.add(separator);
		
		JPanel panel_10 = new RoundedPanel(20);
		panel_10.setBackground(new Color(161, 137, 131, 150));
		panel_10.setBounds(86, 115, 852, 468);
		panel_4.add(panel_10);
		panel_10.setLayout(null);
		
		RoundedPanel activeProgram_pnl = new RoundedPanel(20);
		activeProgram_pnl.setBounds(310, 42, 230, 385);
		panel_10.add(activeProgram_pnl);
		activeProgram_pnl.setLayout(null);
		activeProgram_pnl.setBackground(new Color(161, 137, 131, 250));
		
		JLabel activeprog_lbl = new JLabel("ACTIVE PROGRAMS");
		activeprog_lbl.setHorizontalAlignment(SwingConstants.CENTER);
		activeprog_lbl.setForeground(new Color(255, 255, 255));
		activeprog_lbl.setFont(new Font("Tahoma", Font.BOLD, 16));
		activeprog_lbl.setBounds(10, 11, 210, 34);
		activeProgram_pnl.add(activeprog_lbl);
		
		JTextArea txtBSIT = new JTextArea();
		txtBSIT.setText("• Bachelor of Science in \r\nInformation Technology \r\n(BSIT)");
		txtBSIT.setForeground(new Color(255, 255, 255));
		txtBSIT.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtBSIT.setBackground(new Color(161, 137, 131, 250));
		txtBSIT.setBounds(10, 70, 210, 72);
		activeProgram_pnl.add(txtBSIT);
		
		JTextArea txtBSCS = new JTextArea();
		txtBSCS.setText("• Bachelor of Science in\r\nComputer Science\r\n(BSCS)");
		txtBSCS.setForeground(new Color(255, 255, 255));
		txtBSCS.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtBSCS.setBackground(new Color(161, 137, 131, 250));
		txtBSCS.setBounds(10, 180, 210, 72);
		activeProgram_pnl.add(txtBSCS);
		
		JTextArea txtBSCpE = new JTextArea();
		txtBSCpE.setText("• Bachelor of Science in\r\nComputer Engineering\r\n(BSCpE)");
		txtBSCpE.setForeground(new Color(255, 255, 255));
		txtBSCpE.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtBSCpE.setBackground(new Color(161, 137, 131, 250));
		txtBSCpE.setBounds(10, 290, 210, 72);
		activeProgram_pnl.add(txtBSCpE);
		
		RoundedPanel avgEnroll_pnl = new RoundedPanel(20);
		avgEnroll_pnl.setBounds(580, 42, 230, 385);
		panel_10.add(avgEnroll_pnl);
		avgEnroll_pnl.setLayout(null);
		avgEnroll_pnl.setBackground(new Color(161, 137, 131, 250));
		
		JLabel avgenrll_lbl = new JLabel("TOTAL ENROLLMENTS");
		avgenrll_lbl.setHorizontalAlignment(SwingConstants.CENTER);
		avgenrll_lbl.setForeground(new Color(255, 255, 255));
		avgenrll_lbl.setFont(new Font("Tahoma", Font.BOLD, 16));
		avgenrll_lbl.setBounds(10, 11, 210, 34);
		avgEnroll_pnl.add(avgenrll_lbl);
		
		JTextArea txtrstYear = new JTextArea();
		txtrstYear.setText("===1st Year===");
		txtrstYear.setForeground(new Color(255, 255, 255));
		txtrstYear.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrstYear.setBackground(new Color(161, 137, 131, 250));
		txtrstYear.setBounds(39, 57, 151, 24);
		avgEnroll_pnl.add(txtrstYear);
		
		JTextArea txtrstYear_4 = new JTextArea();
		txtrstYear_4.setText("===2nd Year===");
		txtrstYear_4.setForeground(new Color(255, 255, 255));
		txtrstYear_4.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrstYear_4.setBackground(new Color(161, 137, 131, 250));
		txtrstYear_4.setBounds(39, 138, 151, 24);
		avgEnroll_pnl.add(txtrstYear_4);
		
		JTextArea txtrrdYear = new JTextArea();
		txtrrdYear.setText("===3rd Year===");
		txtrrdYear.setForeground(new Color(255, 255, 255));
		txtrrdYear.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrrdYear.setBackground(new Color(161, 137, 131, 250));
		txtrrdYear.setBounds(39, 219, 151, 24);
		avgEnroll_pnl.add(txtrrdYear);
		
		JTextArea txtrthYear = new JTextArea();
		txtrthYear.setText("===4th Year===");
		txtrthYear.setForeground(new Color(255, 255, 255));
		txtrthYear.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrthYear.setBackground(new Color(161, 137, 131, 250));
		txtrthYear.setBounds(39, 300, 151, 24);
		avgEnroll_pnl.add(txtrthYear);
		
		lblTot1 = new JLabel("");
		lblTot1.setVerticalAlignment(SwingConstants.TOP);
		lblTot1.setHorizontalAlignment(SwingConstants.CENTER);
		lblTot1.setForeground(new Color(91, 44, 0));
		lblTot1.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTot1.setBounds(92, 85, 46, 46);
		avgEnroll_pnl.add(lblTot1);
		
		lblTot2 = new JLabel("");
		lblTot2.setVerticalAlignment(SwingConstants.TOP);
		lblTot2.setHorizontalAlignment(SwingConstants.CENTER);
		lblTot2.setForeground(new Color(91, 44, 0));
		lblTot2.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTot2.setBounds(92, 166, 46, 46);
		avgEnroll_pnl.add(lblTot2);
		
		lblTot3 = new JLabel("");
		lblTot3.setVerticalAlignment(SwingConstants.TOP);
		lblTot3.setHorizontalAlignment(SwingConstants.CENTER);
		lblTot3.setForeground(new Color(91, 44, 0));
		lblTot3.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTot3.setBounds(92, 247, 46, 46);
		avgEnroll_pnl.add(lblTot3);
		
		lblTot4 = new JLabel("");
		lblTot4.setVerticalAlignment(SwingConstants.TOP);
		lblTot4.setHorizontalAlignment(SwingConstants.CENTER);
		lblTot4.setForeground(new Color(91, 44, 0));
		lblTot4.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTot4.setBounds(92, 328, 46, 46);
		avgEnroll_pnl.add(lblTot4);
		
		RoundedPanel totalReg_pnl = new RoundedPanel(20);
		totalReg_pnl.setBounds(40, 42, 230, 385);
		panel_10.add(totalReg_pnl);
		totalReg_pnl.setLayout(null);
		totalReg_pnl.setBackground(new Color(161, 137, 131, 250));
		
		JLabel ttlreg_lbl = new JLabel("TOTAL REGISTRATIONS");
		ttlreg_lbl.setHorizontalAlignment(SwingConstants.CENTER);
		ttlreg_lbl.setForeground(new Color(255, 255, 255));
		ttlreg_lbl.setFont(new Font("Tahoma", Font.BOLD, 16));
		ttlreg_lbl.setBounds(10, 11, 210, 34);
		totalReg_pnl.add(ttlreg_lbl);
		
		JTextArea txtrBsit = new JTextArea();
		txtrBsit.setText("===BSIT===");
		txtrBsit.setForeground(new Color(255, 255, 255));
		txtrBsit.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrBsit.setBackground(new Color(161, 137, 131, 250));
		txtrBsit.setBounds(54, 70, 122, 24);
		totalReg_pnl.add(txtrBsit);
		
		JTextArea txtrBscs = new JTextArea();
		txtrBscs.setText("===BSCS===");
		txtrBscs.setForeground(new Color(255, 255, 255));
		txtrBscs.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrBscs.setBackground(new Color(161, 137, 131, 250));
		txtrBscs.setBounds(54, 174, 122, 24);
		totalReg_pnl.add(txtrBscs);
		
		JTextArea txtrBscpe = new JTextArea();
		txtrBscpe.setText("===BSCpE===");
		txtrBscpe.setForeground(new Color(255, 255, 255));
		txtrBscpe.setFont(new Font("Tahoma", Font.BOLD, 16));
		txtrBscpe.setBackground(new Color(161, 137, 131, 250));
		txtrBscpe.setBounds(47, 278, 135, 24);
		totalReg_pnl.add(txtrBscpe);
		
		lblTotalIT = new JLabel("");
		lblTotalIT.setVerticalAlignment(SwingConstants.TOP);
		lblTotalIT.setForeground(new Color(91, 44, 0));
		lblTotalIT.setHorizontalAlignment(SwingConstants.CENTER);
		lblTotalIT.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTotalIT.setBounds(94, 115, 46, 46);
		totalReg_pnl.add(lblTotalIT);
		
		lblTotalCS = new JLabel("");
		lblTotalCS.setVerticalAlignment(SwingConstants.TOP);
		lblTotalCS.setHorizontalAlignment(SwingConstants.CENTER);
		lblTotalCS.setForeground(new Color(91, 44, 0));
		lblTotalCS.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTotalCS.setBounds(94, 222, 46, 46);
		totalReg_pnl.add(lblTotalCS);
		
		lblTotalCpE = new JLabel("");
		lblTotalCpE.setVerticalAlignment(SwingConstants.TOP);
		lblTotalCpE.setHorizontalAlignment(SwingConstants.CENTER);
		lblTotalCpE.setForeground(new Color(91, 44, 0));
		lblTotalCpE.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblTotalCpE.setBounds(94, 329, 46, 46);
		totalReg_pnl.add(lblTotalCpE);
		
		cbDashboardSemester = new JComboBox<Object>();
		cbDashboardSemester.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				dashboardMetrics();
			}
		});
		cbDashboardSemester.setBackground(new Color(255, 237, 223));
		cbDashboardSemester.setModel(new DefaultComboBoxModel<Object>(new String[] {"All Semesters", "1st Semester", "2nd Semester"}));
		cbDashboardSemester.setFont(new Font("Bookman Old Style", Font.PLAIN, 16));
		cbDashboardSemester.setBounds(737, 73, 200, 30);
		panel_4.add(cbDashboardSemester);
		
		JLabel dashmetrics_lbl_5 = new JLabel("A.Y. 2024-2025");
		dashmetrics_lbl_5.setFont(new Font("Bookman Old Style", Font.BOLD, 16));
		dashmetrics_lbl_5.setBackground(Color.WHITE);
		dashmetrics_lbl_5.setBounds(86, 73, 542, 30);
		panel_4.add(dashmetrics_lbl_5);
		
		panel_7 = new JPanel();
		panel_7.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableAR.clearSelection();
			}
		});
		panel_7.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_7, "name_143613776943900");
		panel_7.setLayout(null);
		
		JSeparator separator_3 = new JSeparator();
		separator_3.setForeground(new Color(91, 44, 0));
		separator_3.setBounds(20, 52, 984, 10);
		panel_7.add(separator_3);
		
		JLabel dashmetrics_lbl_3 = new JLabel("APPLICANT REQUESTS");
		dashmetrics_lbl_3.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_3.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3.setBackground(Color.WHITE);
		dashmetrics_lbl_3.setBounds(10, 11, 1005, 30);
		panel_7.add(dashmetrics_lbl_3);
		
		JScrollPane scrollPane_1_1 = new JScrollPane();
		scrollPane_1_1.setBounds(37, 119, 950, 520);
		panel_7.add(scrollPane_1_1);
		
		tableAR = new JTable();
		tableAR.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
		tableAR.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tableAR.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableAR.setFillsViewportHeight(true);
		tableAR.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Fullname", "Program", "Year Level", "Semester", "Type", "Initial Payment", "Applicant ID"
			}
		));
		scrollPane_1_1.setViewportView(tableAR);
		
		cbProgram_1_1 = new JComboBox<Object>();
		cbProgram_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadAR();
			}
		});
		cbProgram_1_1.setModel(new DefaultComboBoxModel<Object>(new String[] {"Program", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbProgram_1_1.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbProgram_1_1.setBounds(37, 83, 300, 30);
		panel_7.add(cbProgram_1_1);
		
		cbYrLvl_1 = new JComboBox<Object>();
		cbYrLvl_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadAR();
			}
		});
		cbYrLvl_1.setModel(new DefaultComboBoxModel<Object>(new String[] {"Year Level", "1st Year (Freshman)", "2nd Year (Sophomore)", "3rd Year (Junior)", "4th Year (Senior)"}));
		cbYrLvl_1.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbYrLvl_1.setBounds(347, 83, 160, 30);
		panel_7.add(cbYrLvl_1);
		
		cbType = new JComboBox<Object>();
		cbType.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadAR();
			}
		});
		cbType.setModel(new DefaultComboBoxModel<Object>(new String[] {"Type", "Regular", "Irregular"}));
		cbType.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbType.setBounds(642, 83, 75, 30);
		panel_7.add(cbType);
		
		//VIEW
		RoundedButton btnView = new RoundedButton("Next");
		btnView.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnView.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnView.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnView.setBackground(new Color(91, 44, 0));
			}
		});
		btnView.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				viewApplicant();
			}
		});
		btnView.setText("View");
		btnView.setForeground(Color.WHITE);
		btnView.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnView.setBackground(new Color(91, 44, 0));
		btnView.setBounds(727, 83, 80, 31);
		panel_7.add(btnView);
		
		//ACCEPT
		RoundedButton btnAccept = new RoundedButton("");
		btnAccept.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnAccept.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnAccept.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnAccept.setBackground(new Color(91, 44, 0));
			}
		});
		btnAccept.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				decideApplication(true);
			}
		});
		btnAccept.setText("Accept");
		btnAccept.setForeground(Color.WHITE);
		btnAccept.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnAccept.setBackground(new Color(91, 44, 0));
		btnAccept.setBounds(817, 83, 80, 31);
		panel_7.add(btnAccept);
		
		
		//REJECT
		RoundedButton btnReject2 = new RoundedButton("");
		btnReject2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnReject2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnReject2.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnReject2.setBackground(new Color(91, 44, 0));
			}
		});
		btnReject2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				decideApplication(false);
			}
		});
		btnReject2.setText("Reject");
		btnReject2.setForeground(Color.WHITE);
		btnReject2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnReject2.setBackground(new Color(91, 44, 0));
		btnReject2.setBounds(907, 83, 80, 31);
		panel_7.add(btnReject2);
		
		cbSemester = new JComboBox<Object>();
		cbSemester.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadAR();
			}
		});
		cbSemester.setModel(new DefaultComboBoxModel<Object>(new String[] {"Semester", "1st Semester", "2nd Semester"}));
		cbSemester.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbSemester.setBounds(517, 83, 115, 30);
		panel_7.add(cbSemester);
		
		panel_6 = new JPanel();
		panel_6.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableCM.clearSelection();
			}
		});
		panel_6.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_6, "name_143613793961500");
		panel_6.setLayout(null);
		
		JSeparator separator_2 = new JSeparator();
		separator_2.setForeground(new Color(91, 44, 0));
		separator_2.setBounds(20, 52, 984, 10);
		panel_6.add(separator_2);
		
		JLabel dashmetrics_lbl_2 = new JLabel("COURSE MANAGEMENT");
		dashmetrics_lbl_2.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2.setBackground(Color.WHITE);
		dashmetrics_lbl_2.setBounds(10, 11, 1005, 30);
		panel_6.add(dashmetrics_lbl_2);
		
		JScrollPane scrollPane_1 = new JScrollPane();
		scrollPane_1.setBounds(37, 119, 950, 520);
		panel_6.add(scrollPane_1);
		
		
		tableCM = new JTable();
		tableCM.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
		    @Override
		    public void valueChanged(ListSelectionEvent e) {

		    	if (!e.getValueIsAdjusting() && tableCM.getSelectedRow() != -1) {

		    		int selectedRow = tableCM.getSelectedRow();
		            
		            // Get the values from the selected row
		            String courseCode = (String) tableCM.getValueAt(selectedRow, 0);  // 1st column
		            String courseName = (String) tableCM.getValueAt(selectedRow, 1);  // 2nd column
		            String semester = (String) tableCM.getValueAt(selectedRow, 2);    // 3rd column
		            String yearLevel = (String) tableCM.getValueAt(selectedRow, 3);   // 4th column
		            String instructor = (String) tableCM.getValueAt(selectedRow, 4);  // 5th column
		            String units = (String) tableCM.getValueAt(selectedRow, 5);       // 6th column
		            String dow = (String) tableCM.getValueAt(selectedRow, 8);         // 9th column
		            String time = (String) tableCM.getValueAt(selectedRow, 9);        // 10th column
		            String room = (String) tableCM.getValueAt(selectedRow, 10);       // 11th column
		            String program = (String) tableCM.getValueAt(selectedRow, 12);    // 13th column
		            String courseID = (String) tableCM.getValueAt(selectedRow, 11);

		            // Set the values into the respective fields in panel_6_2 (Update Panel)
		            cbUpProgram.setSelectedItem(program);   // 13th column -> cbProgram_1
		            tfUpCourseCode.setText(courseCode);     // 1st column -> tfUpCourseCode
		            tfUpCourseName.setText(courseName);     // 2nd column -> tfUpCourseName
		            cbUpSemester.setSelectedItem(semester); // 3rd column -> cbUpSemester
		            cbUpYearlvl.setSelectedItem(yearLevel); // 4th column -> cbUpYearlvl
		            tfUpInstructor.setText(instructor);     // 5th column -> tfUpInstructor
		            cbUpUnits.setSelectedItem(units);       // 6th column -> cbUpUnits
		            cbUpDOW.setSelectedItem(dow);           // 9th column -> cbUpDOW
		            tfUpTime.setText(time);                 // 10th column -> tfUpTime
		            tfUpRoom.setText(room);                 // 11th column -> tfUpRoom
		            tfCourseID.setText(courseID);
		            
		            tfCourseID.setVisible(false);
		        }
		    }
		});

		tableCM.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tableCM.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableCM.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Semester", "Year level", "Instructor", "Units", "Schedule", "Fees (Php)", "dow", "time", "room", "courseID", "Program"
			}
		));
		tableCM.setFillsViewportHeight(true);
		scrollPane_1.setViewportView(tableCM);
		
		cbProgram_1 = new JComboBox<Object>();
		cbProgram_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadCM();
			}
		});
		cbProgram_1.setModel(new DefaultComboBoxModel<Object>(new String[] {"Program", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbProgram_1.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbProgram_1.setBounds(37, 83, 300, 30);
		panel_6.add(cbProgram_1);
		
		RoundedButton btnUpdate = new RoundedButton("Update");
		btnUpdate.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				int selectedRow = tableCM.getSelectedRow();
				 
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Please select a course first.");
                } else {
    				switchPanel(panel_6_2);
                }
				
			}
		});
		btnUpdate.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnUpdate.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnUpdate.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnUpdate.setBackground(new Color(91, 44, 0));
			}
		});
		btnUpdate.setText("Update");
		btnUpdate.setForeground(Color.WHITE);
		btnUpdate.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnUpdate.setBackground(new Color(91, 44, 0));
		btnUpdate.setBounds(882, 82, 105, 31);
		panel_6.add(btnUpdate);
		
		RoundedButton btnAdd = new RoundedButton("Add");
		btnAdd.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnAdd.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnAdd.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnAdd.setBackground(new Color(91, 44, 0));
			}
		});
		btnAdd.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_6_1);
			}
		});
		btnAdd.setText("Add");
		btnAdd.setForeground(Color.WHITE);
		btnAdd.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnAdd.setBackground(new Color(91, 44, 0));
		btnAdd.setBounds(767, 82, 105, 31);
		panel_6.add(btnAdd);
		
		cbSemester2 = new JComboBox<Object>();
		cbSemester2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadCM();
			}
		});
		cbSemester2.setModel(new DefaultComboBoxModel<Object>(new String[] {"Semester", "1st Semester", "2nd Semester"}));
		cbSemester2.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbSemester2.setBounds(517, 83, 160, 30);
		panel_6.add(cbSemester2);
		
		cbYrLvl_3 = new JComboBox<Object>();
		cbYrLvl_3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadCM();
			}
		});
		cbYrLvl_3.setModel(new DefaultComboBoxModel<Object>(new String[] {"Year Level", "1st Year", "2nd Year", "3rd Year", "4th Year"}));
		cbYrLvl_3.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbYrLvl_3.setBounds(347, 83, 160, 30);
		panel_6.add(cbYrLvl_3);
		
		panel_5 = new JPanel();
		panel_5.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_5, "name_143613812161300");
		panel_5.setLayout(null);
		
		JSeparator separator_1 = new JSeparator();
		separator_1.setForeground(new Color(91, 44, 0));
		separator_1.setBounds(20, 52, 984, 10);
		panel_5.add(separator_1);
		
		JLabel dashmetrics_lbl_1 = new JLabel("ENROLLED STUDENTS");
		dashmetrics_lbl_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_1.setBackground(Color.WHITE);
		dashmetrics_lbl_1.setBounds(10, 11, 1005, 30);
		panel_5.add(dashmetrics_lbl_1);
		
		JScrollPane scrollPane = new JScrollPane();
		scrollPane.setBounds(37, 119, 950, 520);
		panel_5.add(scrollPane);
		
		tableES = new JTable();
		tableES.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableES.setFillsViewportHeight(true);
		tableES.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Program", "Student ID", "Fullname", "Year Level", "Semester", "Type"
			}
		));
		scrollPane.setViewportView(tableES);
		
		cbSemester3 = new JComboBox<Object>();
		cbSemester3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadES();
			}
		});
		cbSemester3.setModel(new DefaultComboBoxModel<Object>(new String[] {"Semester", "1st Semester", "2nd Semester"}));
		cbSemester3.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbSemester3.setBounds(517, 83, 160, 30);
		panel_5.add(cbSemester3);
		loadCM();
		
		cbProgram = new JComboBox<Object>();
		cbProgram.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadES();
			}
		});
		cbProgram.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbProgram.setModel(new DefaultComboBoxModel<Object>(new String[] {"Program", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbProgram.setBounds(37, 83, 300, 30);
		panel_5.add(cbProgram);
		
		cbYrLvl = new JComboBox<Object>();
		cbYrLvl.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadES();
			}
		});
		cbYrLvl.setModel(new DefaultComboBoxModel<Object>(new String[] {"Year Level", "1st Year (Freshman)", "2nd Year (Sophomore)", "3rd Year (Junior)", "4th Year (Senior)"}));
		cbYrLvl.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbYrLvl.setBounds(347, 83, 160, 30);
		panel_5.add(cbYrLvl);
		
		textField = new JTextField();
		textField.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				Tables.search(tableES, textField.getText());
			}
		});
		textField.setFont(new Font("Tahoma", Font.PLAIN, 14));
		textField.setBounds(837, 84, 150, 30);
		panel_5.add(textField);
		textField.setColumns(10);
		
		JLabel lblNewLabel_1 = new JLabel("SEARCH:");
		lblNewLabel_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_1.setBounds(747, 84, 80, 30);
		panel_5.add(lblNewLabel_1);
		
		panel_9 = new JPanel();
		panel_9.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableIS.clearSelection();
			}
		});
		panel_9.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_9, "name_143613830436900");
		panel_9.setLayout(null);
		
		JSeparator separator_3_2 = new JSeparator();
		separator_3_2.setForeground(new Color(91, 44, 0));
		separator_3_2.setBounds(20, 52, 984, 10);
		panel_9.add(separator_3_2);
		
		JLabel dashmetrics_lbl_3_2 = new JLabel("IRREGULAR STUDENTS MANAGEMENT");
		dashmetrics_lbl_3_2.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_3_2.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3_2.setBackground(Color.WHITE);
		dashmetrics_lbl_3_2.setBounds(10, 11, 1005, 30);
		panel_9.add(dashmetrics_lbl_3_2);
		
		JScrollPane scrollPane_1_1_1_1 = new JScrollPane();
		scrollPane_1_1_1_1.setBounds(37, 119, 950, 520);
		panel_9.add(scrollPane_1_1_1_1);
		
		tableIS = new JTable();
		
		tableIS.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
			@Override
			public void valueChanged(ListSelectionEvent e) {
				if (!e.getValueIsAdjusting()) {
					showIrregularStudent();
				}
			}
		});
		
		tableIS.setFillsViewportHeight(true);
		tableIS.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableIS.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Student ID", "Fullname", "Program", "Semester", "Year Level", "ApplicantID"
			}
		));
		scrollPane_1_1_1_1.setViewportView(tableIS);
		
		
		RoundedButton btnEnroll = new RoundedButton("Next");
		btnEnroll.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnEnroll.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnEnroll.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnEnroll.setBackground(new Color(91, 44, 0));
			}
		});
		btnEnroll.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
					
				int selectedRow = tableIS.getSelectedRow();
				 
                if (selectedRow == -1) {
                    JOptionPane.showMessageDialog(null, "Please select a Student first.");
                } else {
                	loadISE();
    				switchPanel(panel_9_1);
                }
                
			}
		});
		btnEnroll.setText("Enroll in Courses");
		btnEnroll.setForeground(Color.WHITE);
		btnEnroll.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnEnroll.setBackground(new Color(91, 44, 0));
		btnEnroll.setBounds(837, 83, 150, 31);
		panel_9.add(btnEnroll);
		
		cbProgram3 = new JComboBox<Object>();
		cbProgram3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadIS();
			}
		});
		cbProgram3.setModel(new DefaultComboBoxModel<Object>(new String[] {"Program", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbProgram3.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbProgram3.setBounds(37, 83, 300, 30);
		panel_9.add(cbProgram3);
		
		cbYrLvl3 = new JComboBox<Object>();
		cbYrLvl3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadIS();
			}
		});
		cbYrLvl3.setModel(new DefaultComboBoxModel<Object>(new String[] {"Year Level", "1st Year (Freshman)", "2nd Year (Sophomore)", "3rd Year (Junior)", "4th Year (Senior)"}));
		cbYrLvl3.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbYrLvl3.setBounds(347, 83, 160, 30);
		panel_9.add(cbYrLvl3);
		
		cbSemester4 = new JComboBox<Object>();
		cbSemester4.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				loadIS();
			}
		});
		cbSemester4.setModel(new DefaultComboBoxModel<Object>(new String[] {"Semester", "1st Semester", "2nd Semester"}));
		cbSemester4.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbSemester4.setBounds(517, 83, 160, 30);
		panel_9.add(cbSemester4);
		
		panel_8 = new JPanel();
		panel_8.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableDR.clearSelection();
			}
		});
		panel_8.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_8, "name_143613848678600");
		panel_8.setLayout(null);
		
		JSeparator separator_3_1 = new JSeparator();
		separator_3_1.setForeground(new Color(91, 44, 0));
		separator_3_1.setBounds(20, 52, 984, 10);
		panel_8.add(separator_3_1);
		
		JLabel dashmetrics_lbl_3_1 = new JLabel("DROP REQUESTS");
		dashmetrics_lbl_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_3_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3_1.setBackground(Color.WHITE);
		dashmetrics_lbl_3_1.setBounds(10, 11, 1005, 30);
		panel_8.add(dashmetrics_lbl_3_1);
		
		JScrollPane scrollPane_1_1_1 = new JScrollPane();
		scrollPane_1_1_1.setBounds(37, 119, 950, 520);
		panel_8.add(scrollPane_1_1_1);
		
		tableDR = new JTable();
		tableDR.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableDR.setFillsViewportHeight(true);
		tableDR.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Student ID", "Fullname", "Course Code", "Course Name", "Year Level", "Semester", "Reason", "ApplicantCourseID"
			}
		));
		scrollPane_1_1_1.setViewportView(tableDR);
		
		//APPROVE DROP
		RoundedButton btnApprove = new RoundedButton("Next");
		btnApprove.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnApprove.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnApprove.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnApprove.setBackground(new Color(91, 44, 0));
			}
		});
		btnApprove.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				decideDropRequest(true);
			}
		});
		btnApprove.setText("Approve");
		btnApprove.setForeground(Color.WHITE);
		btnApprove.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnApprove.setBackground(new Color(91, 44, 0));
		btnApprove.setBounds(767, 81, 105, 31);
		panel_8.add(btnApprove);
		
		RoundedButton btnReject = new RoundedButton("Next");
		btnReject.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnReject.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnReject.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnReject.setBackground(new Color(91, 44, 0));
			}
		});
		btnReject.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				decideDropRequest(false);
			}
		});
		btnReject.setText("Reject");
		btnReject.setForeground(Color.WHITE);
		btnReject.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnReject.setBackground(new Color(91, 44, 0));
		btnReject.setBounds(882, 81, 105, 31);
		panel_8.add(btnReject);
		
		textField_1 = new JTextField();
		textField_1.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				Tables.search(tableDR, textField_1.getText());
			}
		});
		textField_1.setFont(new Font("Tahoma", Font.PLAIN, 14));
		textField_1.setColumns(10);
		textField_1.setBounds(109, 82, 200, 30);
		panel_8.add(textField_1);
		
		JLabel lblNewLabel_1_1 = new JLabel("SEARCH:");
		lblNewLabel_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_1_1.setBounds(37, 81, 62, 30);
		panel_8.add(lblNewLabel_1_1);
		
		panel_6_1 = new JPanel();
		panel_6_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_6_1, "name_143613867340100");
		panel_6_1.setLayout(null);
		
		RoundedPanel panel_10_1 = new RoundedPanel(20);
		panel_10_1.setLayout(null);
		panel_10_1.setBackground(new Color(161, 137, 131, 150));
		panel_10_1.setBounds(162, 73, 700, 574);
		panel_6_1.add(panel_10_1);
		
		JLabel dashmetrics_lbl_4 = new JLabel("ADD COURSE");
		dashmetrics_lbl_4.setForeground(new Color(255, 255, 255));
		dashmetrics_lbl_4.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4.setBackground(Color.WHITE);
		dashmetrics_lbl_4.setBounds(10, 11, 680, 30);
		panel_10_1.add(dashmetrics_lbl_4);
		
		JSeparator separator_3_3 = new JSeparator();
		separator_3_3.setForeground(new Color(91, 44, 0));
		separator_3_3.setBounds(10, 52, 680, 10);
		panel_10_1.add(separator_3_3);
		
		RoundedButton btnBack = new RoundedButton("Next");
		btnBack.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_6);
			}
		});
		btnBack.setText("Back");
		btnBack.setForeground(Color.WHITE);
		btnBack.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack.setBackground(new Color(91, 44, 0));
		btnBack.setBounds(10, 532, 105, 31);
		panel_10_1.add(btnBack);
		
		tfCourseCode = new JTextField();
		tfCourseCode.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tfCourseCode.setForeground(new Color(0, 0, 0));
		tfCourseCode.setBounds(185, 186, 197, 30);
		panel_10_1.add(tfCourseCode);
		tfCourseCode.setColumns(10);
		
		JLabel lblNewLabel_4 = new JLabel("---- Course Details ----");
		lblNewLabel_4.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4.setForeground(new Color(255, 255, 255));
		lblNewLabel_4.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4.setBounds(175, 145, 369, 30);
		panel_10_1.add(lblNewLabel_4);
		
		JLabel lblNewLabel_4_1 = new JLabel("Program: ");
		lblNewLabel_4_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblNewLabel_4_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1.setBounds(163, 104, 80, 30);
		panel_10_1.add(lblNewLabel_4_1);
		
		JLabel lblNewLabel_4_1_1 = new JLabel("Course Code:");
		lblNewLabel_4_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1.setBounds(55, 186, 125, 30);
		panel_10_1.add(lblNewLabel_4_1_1);
		
		JLabel lblNewLabel_4_1_1_1 = new JLabel("Course Name:");
		lblNewLabel_4_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1.setBounds(55, 227, 125, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1 = new JLabel("Instructor:");
		lblNewLabel_4_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1.setBounds(55, 268, 125, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1 = new JLabel("Units:");
		lblNewLabel_4_1_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1.setBounds(392, 268, 50, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1 = new JLabel("---- Schedule ----");
		lblNewLabel_4_1_1_1_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1_1.setBounds(205, 310, 310, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1 = new JLabel("Day of the Week:");
		lblNewLabel_4_1_1_1_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1.setBounds(163, 351, 140, 20);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_1 = new JLabel("Time:");
		lblNewLabel_4_1_1_1_1_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_1.setBounds(163, 392, 140, 20);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_1_1 = new JLabel("Room #:");
		lblNewLabel_4_1_1_1_1_1_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1_1_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1_1_1_1_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_1_1.setBounds(163, 433, 140, 20);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1_1_1_1_1);
		
		cbAddProgram = new JComboBox<Object>();
		cbAddProgram.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbAddProgram.setFont(new Font("Tahoma", Font.PLAIN, 13));
		cbAddProgram.setBounds(253, 104, 315, 30);
		panel_10_1.add(cbAddProgram);
		
		JSeparator separator_3_3_1 = new JSeparator();
		separator_3_3_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1.setBounds(10, 511, 680, 10);
		panel_10_1.add(separator_3_3_1);
		
		tfCourseName = new JTextField();
		tfCourseName.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tfCourseName.setForeground(Color.BLACK);
		tfCourseName.setColumns(10);
		tfCourseName.setBounds(185, 227, 197, 30);
		panel_10_1.add(tfCourseName);
		
		tfInstructor = new JTextField();
		tfInstructor.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tfInstructor.setForeground(Color.BLACK);
		tfInstructor.setColumns(10);
		tfInstructor.setBounds(185, 269, 197, 30);
		panel_10_1.add(tfInstructor);
		
		tfAddTime = new JTextField();
		tfAddTime.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfAddTime.setForeground(Color.BLACK);
		tfAddTime.setColumns(10);
		tfAddTime.setBounds(315, 387, 200, 30);
		panel_10_1.add(tfAddTime);
		
		tfAddRoom = new JTextField();
		tfAddRoom.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfAddRoom.setForeground(Color.BLACK);
		tfAddRoom.setColumns(10);
		tfAddRoom.setBounds(315, 428, 200, 30);
		panel_10_1.add(tfAddRoom);
		
		RoundedButton btnAddCourse = new RoundedButton("Next");
		btnAddCourse.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnAddCourse.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnAddCourse.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnAddCourse.setBackground(new Color(102, 40, 0));
			}
		});
		btnAddCourse.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				addCourse();
			}
		});
		btnAddCourse.setText("Add");
		btnAddCourse.setForeground(Color.WHITE);
		btnAddCourse.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnAddCourse.setBackground(new Color(91, 44, 0));
		btnAddCourse.setBounds(585, 532, 105, 31);
		panel_10_1.add(btnAddCourse);
		
		cbAddUnits = new JComboBox<Object>();
		cbAddUnits.addActionListener(new ActionListener() {
		    @Override
		    public void actionPerformed(ActionEvent e) {
		        String selectedValue = (String) cbAddUnits.getSelectedItem();
		        
		        if (selectedValue != null && !selectedValue.isEmpty()) {
		            int value = Integer.parseInt(selectedValue);
		            
		            int result = value * 250;
		            
		            tfFees.setText(String.valueOf(result));
		        } else {
		            tfFees.setText("");
		        }
		    }
		});
		cbAddUnits.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "2", "3"}));
		cbAddUnits.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbAddUnits.setBounds(452, 268, 65, 30);
		panel_10_1.add(cbAddUnits);
		
		JLabel lblNewLabel_4_1_1_3 = new JLabel("Semester:");
		lblNewLabel_4_1_1_3.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_3.setBounds(392, 185, 80, 30);
		panel_10_1.add(lblNewLabel_4_1_1_3);
		
		JLabel lblNewLabel_4_1_1_1_3 = new JLabel("Year Level:");
		lblNewLabel_4_1_1_1_3.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_3.setBounds(392, 227, 95, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1_3);
		
		cbAddYearlvl = new JComboBox<Object>();
		cbAddYearlvl.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Year", "2nd Year", "3rd Year", "4th Year"}));
		cbAddYearlvl.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbAddYearlvl.setBounds(497, 227, 140, 30);
		panel_10_1.add(cbAddYearlvl);
		
		cbAddSemester = new JComboBox<Object>();
		cbAddSemester.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Semester", "2nd Semester"}));
		cbAddSemester.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbAddSemester.setBounds(482, 186, 155, 30);
		panel_10_1.add(cbAddSemester);
		
		JLabel lblNewLabel_4_1_1_1_1_1_3 = new JLabel("Fees:");
		lblNewLabel_4_1_1_1_1_1_3.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1_3.setBounds(527, 268, 41, 30);
		panel_10_1.add(lblNewLabel_4_1_1_1_1_1_3);
		
		tfFees = new JTextField();
		tfFees.setEditable(false);
		tfFees.setForeground(Color.BLACK);
		tfFees.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tfFees.setColumns(10);
		tfFees.setBounds(578, 268, 59, 30);
		panel_10_1.add(tfFees);
		
		cbAddDOW = new JComboBox<Object>();
		cbAddDOW.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"}));
		cbAddDOW.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbAddDOW.setBounds(315, 345, 200, 30);
		panel_10_1.add(cbAddDOW);
		
		JLabel dashmetrics_lbl_2_1 = new JLabel("COURSE MANAGEMENT");
		dashmetrics_lbl_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_1.setBackground(Color.WHITE);
		dashmetrics_lbl_2_1.setBounds(10, 11, 1005, 30);
		panel_6_1.add(dashmetrics_lbl_2_1);
		
		JSeparator separator_2_1 = new JSeparator();
		separator_2_1.setForeground(new Color(91, 44, 0));
		separator_2_1.setBounds(20, 52, 984, 10);
		panel_6_1.add(separator_2_1);
		
		panel_6_2 = new JPanel();
		panel_6_2.setLayout(null);
		panel_6_2.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_6_2, "name_143613886460000");
		
		RoundedPanel panel_10_1_1 = new RoundedPanel(20);
		panel_10_1_1.setLayout(null);
		panel_10_1_1.setBackground(new Color(161, 137, 131, 150));
		panel_10_1_1.setBounds(162, 73, 700, 574);
		panel_6_2.add(panel_10_1_1);
		
		JLabel dashmetrics_lbl_4_1 = new JLabel("UPDATE COURSE");
		dashmetrics_lbl_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1.setBounds(10, 11, 680, 30);
		panel_10_1_1.add(dashmetrics_lbl_4_1);
		
		JSeparator separator_3_3_2 = new JSeparator();
		separator_3_3_2.setForeground(new Color(91, 44, 0));
		separator_3_3_2.setBounds(10, 52, 680, 10);
		panel_10_1_1.add(separator_3_3_2);
		
		RoundedButton btnBack_1 = new RoundedButton("Next");
		btnBack_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_6);
			}
		});
		btnBack_1.setText("Back");
		btnBack_1.setForeground(Color.WHITE);
		btnBack_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_1.setBackground(new Color(91, 44, 0));
		btnBack_1.setBounds(10, 532, 105, 31);
		panel_10_1_1.add(btnBack_1);
		
		JSeparator separator_3_3_1_1 = new JSeparator();
		separator_3_3_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1.setBounds(10, 511, 680, 10);
		panel_10_1_1.add(separator_3_3_1_1);
		
		RoundedButton btnUpdate2 = new RoundedButton("Next");
		btnUpdate2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnUpdate2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnUpdate2.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnUpdate2.setBackground(new Color(102, 40, 0));
			}
		});
		btnUpdate2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				updateCourse();
			}
		});
		btnUpdate2.setText("Update");
		btnUpdate2.setForeground(Color.WHITE);
		btnUpdate2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnUpdate2.setBackground(new Color(91, 44, 0));
		btnUpdate2.setBounds(585, 532, 105, 31);
		panel_10_1_1.add(btnUpdate2);
		
		tfUpRoom = new JTextField();
		tfUpRoom.setForeground(Color.BLACK);
		tfUpRoom.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfUpRoom.setColumns(10);
		tfUpRoom.setBounds(315, 429, 200, 30);
		panel_10_1_1.add(tfUpRoom);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_1_1_1 = new JLabel("Room #:");
		lblNewLabel_4_1_1_1_1_1_1_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1_1_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_1_1_1.setBounds(163, 434, 140, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_1_2 = new JLabel("Time:");
		lblNewLabel_4_1_1_1_1_1_1_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_1_2.setBounds(163, 393, 140, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_1_2);
		
		tfUpTime = new JTextField();
		tfUpTime.setForeground(Color.BLACK);
		tfUpTime.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfUpTime.setColumns(10);
		tfUpTime.setBounds(315, 388, 200, 30);
		panel_10_1_1.add(tfUpTime);
		
		cbUpDOW = new JComboBox<Object>();
		cbUpDOW.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday"}));
		cbUpDOW.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbUpDOW.setBounds(315, 346, 200, 30);
		panel_10_1_1.add(cbUpDOW);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2 = new JLabel("Day of the Week:");
		lblNewLabel_4_1_1_1_1_1_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2.setBounds(163, 352, 140, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_2 = new JLabel("---- Schedule ----");
		lblNewLabel_4_1_1_1_1_1_1_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1_1_2.setBounds(205, 311, 310, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_2);
		
		tfUpInstructor = new JTextField();
		tfUpInstructor.setForeground(Color.BLACK);
		tfUpInstructor.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfUpInstructor.setColumns(10);
		tfUpInstructor.setBounds(185, 270, 197, 30);
		panel_10_1_1.add(tfUpInstructor);
		
		JLabel lblNewLabel_4_1_1_1_1_2 = new JLabel("Instructor:");
		lblNewLabel_4_1_1_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_2.setBounds(55, 269, 125, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_2);
		
		JLabel lblNewLabel_4_1_1_1_2 = new JLabel("Course Name:");
		lblNewLabel_4_1_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_2.setBounds(55, 228, 125, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_2);
		
		JLabel lblNewLabel_4_1_1_2 = new JLabel("Course Code:");
		lblNewLabel_4_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_2.setBounds(55, 187, 125, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_2);
		
		tfUpCourseCode = new JTextField();
		tfUpCourseCode.setForeground(Color.BLACK);
		tfUpCourseCode.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfUpCourseCode.setColumns(10);
		tfUpCourseCode.setBounds(185, 187, 197, 30);
		panel_10_1_1.add(tfUpCourseCode);
		
		tfUpCourseName = new JTextField();
		tfUpCourseName.setForeground(Color.BLACK);
		tfUpCourseName.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfUpCourseName.setColumns(10);
		tfUpCourseName.setBounds(185, 228, 197, 30);
		panel_10_1_1.add(tfUpCourseName);
		
		JLabel lblNewLabel_4_1_1_3_1 = new JLabel("Semester:");
		lblNewLabel_4_1_1_3_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_3_1.setBounds(392, 186, 80, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_3_1);
		
		JLabel lblNewLabel_4_1_1_1_3_1 = new JLabel("Year Level:");
		lblNewLabel_4_1_1_1_3_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_3_1.setBounds(392, 228, 95, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_3_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_2 = new JLabel("Units:");
		lblNewLabel_4_1_1_1_1_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1_2.setBounds(392, 269, 50, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_2);
		
		cbUpUnits = new JComboBox<Object>();
		cbUpUnits.addActionListener(new ActionListener() {
			 @Override
			    public void actionPerformed(ActionEvent e) {
			        String selectedValue = (String) cbUpUnits.getSelectedItem();
			        
			        if (selectedValue != null && !selectedValue.isEmpty()) {
			            int value = Integer.parseInt(selectedValue);
			            
			            int result = value * 250;
			            
			            tfUpFees.setText(String.valueOf(result));
			        } else {
			        	tfUpFees.setText("");
			        }
			    }
		});
		cbUpUnits.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "2", "3"}));
		cbUpUnits.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbUpUnits.setBounds(452, 269, 65, 30);
		panel_10_1_1.add(cbUpUnits);
		
		JLabel lblNewLabel_4_1_1_1_1_1_3_1 = new JLabel("Fees:");
		lblNewLabel_4_1_1_1_1_1_3_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_1_1_1_1_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_1_1_1_1_3_1.setBounds(527, 269, 41, 30);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_3_1);
		
		tfUpFees = new JTextField();
		tfUpFees.setEditable(false);
		tfUpFees.setForeground(Color.BLACK);
		tfUpFees.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfUpFees.setColumns(10);
		tfUpFees.setBounds(578, 269, 59, 30);
		panel_10_1_1.add(tfUpFees);
		
		cbUpYearlvl = new JComboBox<Object>();
		cbUpYearlvl.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Year", "2nd Year", "3rd Year", "4th Year"}));
		cbUpYearlvl.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbUpYearlvl.setBounds(497, 228, 140, 30);
		panel_10_1_1.add(cbUpYearlvl);
		
		cbUpSemester = new JComboBox<Object>();
		cbUpSemester.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Semester", "2nd Semester"}));
		cbUpSemester.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbUpSemester.setBounds(482, 187, 155, 30);
		panel_10_1_1.add(cbUpSemester);
		
		JLabel lblNewLabel_4_2 = new JLabel("---- Course Details ----");
		lblNewLabel_4_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_2.setForeground(Color.WHITE);
		lblNewLabel_4_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_2.setBounds(175, 146, 369, 30);
		panel_10_1_1.add(lblNewLabel_4_2);
		
		cbUpProgram = new JComboBox<Object>();
		cbUpProgram.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		cbUpProgram.setFont(new Font("Tahoma", Font.PLAIN, 14));
		cbUpProgram.setBounds(253, 105, 315, 30);
		panel_10_1_1.add(cbUpProgram);
		
		JLabel lblNewLabel_4_1_2 = new JLabel("Program: ");
		lblNewLabel_4_1_2.setHorizontalAlignment(SwingConstants.LEFT);
		lblNewLabel_4_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2.setBounds(163, 105, 80, 30);
		panel_10_1_1.add(lblNewLabel_4_1_2);
		
		tfCourseID = new JTextField();
		tfCourseID.setForeground(Color.BLACK);
		tfCourseID.setFont(new Font("Tahoma", Font.PLAIN, 13));
		tfCourseID.setColumns(10);
		tfCourseID.setBounds(20, 64, 41, 30);
		panel_10_1_1.add(tfCourseID);
		
		JLabel dashmetrics_lbl_2_1_1 = new JLabel("COURSE MANAGEMENT");
		dashmetrics_lbl_2_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_1_1.setBackground(Color.WHITE);
		dashmetrics_lbl_2_1_1.setBounds(10, 11, 1005, 30);
		panel_6_2.add(dashmetrics_lbl_2_1_1);
		
		JSeparator separator_2_1_1 = new JSeparator();
		separator_2_1_1.setForeground(new Color(91, 44, 0));
		separator_2_1_1.setBounds(20, 52, 984, 10);
		panel_6_2.add(separator_2_1_1);
		
		panel_7_1 = new JPanel();
		panel_7_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_7_1, "name_143613906784000");
		panel_7_1.setLayout(null);
		
		JLabel dashmetrics_lbl_3_3 = new JLabel("VIEW APPLICANT DETAILS");
		dashmetrics_lbl_3_3.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_3_3.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3_3.setBackground(Color.WHITE);
		dashmetrics_lbl_3_3.setBounds(10, 11, 1005, 30);
		panel_7_1.add(dashmetrics_lbl_3_3);
		
		JSeparator separator_3_4 = new JSeparator();
		separator_3_4.setForeground(new Color(91, 44, 0));
		separator_3_4.setBounds(22, 52, 980, 10);
		panel_7_1.add(separator_3_4);
		
		JScrollPane scrollPane_2 = new JScrollPane();
		scrollPane_2.setBounds(32, 73, 960, 530);
		panel_7_1.add(scrollPane_2);
		
		textPane = new JTextPane();
		textPane.setContentType("text/html");
		scrollPane_2.setViewportView(textPane);
		
		RoundedButton btnBack_1_1 = new RoundedButton("Next");
		btnBack_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_1_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_1_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_7);
			}
		});
		btnBack_1_1.setText("Back");
		btnBack_1_1.setForeground(Color.WHITE);
		btnBack_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_1_1.setBackground(new Color(91, 44, 0));
		btnBack_1_1.setBounds(42, 614, 105, 31);
		panel_7_1.add(btnBack_1_1);
		
		panel_9_1 = new JPanel();
		panel_9_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableISE.clearSelection();
			}
		});
		panel_9_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_9_1, "name_143613927802200");
		panel_9_1.setLayout(null);
		
		JLabel dashmetrics_lbl_3_2_1 = new JLabel("IRREGULAR STUDENT ENROLLMENT");
		dashmetrics_lbl_3_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_3_2_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3_2_1.setBackground(Color.WHITE);
		dashmetrics_lbl_3_2_1.setBounds(10, 11, 1005, 30);
		panel_9_1.add(dashmetrics_lbl_3_2_1);
		
		JSeparator separator_3_2_1 = new JSeparator();
		separator_3_2_1.setForeground(new Color(91, 44, 0));
		separator_3_2_1.setBounds(20, 52, 984, 10);
		panel_9_1.add(separator_3_2_1);
		
		JScrollPane scrollPane_1_1_1_1_1 = new JScrollPane();
		scrollPane_1_1_1_1_1.setBounds(37, 120, 950, 480);
		panel_9_1.add(scrollPane_1_1_1_1_1);
		
		tableISE = new JTable();
		tableISE.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableISE.setFillsViewportHeight(true);
		tableISE.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Year Level", "Instructor", "Schedule", "courseID"
			}
		));
		scrollPane_1_1_1_1_1.setViewportView(tableISE);
		loadISE();
		
		lblStudID = new JLabel("STUDENT ID:");
		lblStudID.setForeground(new Color(91, 44, 0));
		lblStudID.setHorizontalAlignment(SwingConstants.LEFT);
		lblStudID.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblStudID.setBackground(Color.WHITE);
		lblStudID.setBounds(37, 58, 190, 30);
		panel_9_1.add(lblStudID);
		
		lblProgram = new JLabel("PROGRAM:");
		lblProgram.setHorizontalAlignment(SwingConstants.LEFT);
		lblProgram.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblProgram.setBackground(Color.WHITE);
		lblProgram.setBounds(37, 85, 470, 30);
		panel_9_1.add(lblProgram);
		
		lblYearlvl = new JLabel("YEAR LEVEL:");
		lblYearlvl.setHorizontalAlignment(SwingConstants.TRAILING);
		lblYearlvl.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblYearlvl.setBackground(Color.WHITE);
		lblYearlvl.setBounds(786, 85, 201, 30);
		panel_9_1.add(lblYearlvl);
		
		RoundedButton btnEnrolltoCourse = new RoundedButton("Next");
		btnEnrolltoCourse.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnEnrolltoCourse.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnEnrolltoCourse.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnEnrolltoCourse.setBackground(new Color(102, 40, 0));
			}
		});
		btnEnrolltoCourse.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				enrollInCourse();
			}
		});
		btnEnrolltoCourse.setText("Enroll to Course");
		btnEnrolltoCourse.setForeground(Color.WHITE);
		btnEnrolltoCourse.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnEnrolltoCourse.setBackground(new Color(91, 44, 0));
		btnEnrolltoCourse.setBounds(825, 611, 150, 31);
		panel_9_1.add(btnEnrolltoCourse);
		
		RoundedButton btnBack_1_1_1 = new RoundedButton("Next");
		btnBack_1_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_1_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_1_1_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_1_1_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_1_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_9);
			}
		});
		btnBack_1_1_1.setText("Back");
		btnBack_1_1_1.setForeground(Color.WHITE);
		btnBack_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_1_1_1.setBackground(new Color(91, 44, 0));
		btnBack_1_1_1.setBounds(47, 611, 105, 31);
		panel_9_1.add(btnBack_1_1_1);
		
		lblSemester = new JLabel("SEMESTER:");
		lblSemester.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblSemester.setBackground(Color.WHITE);
		lblSemester.setBounds(575, 85, 201, 30);
		panel_9_1.add(lblSemester);
		
		RoundedButton btnFinish = new RoundedButton("Next");
		btnFinish.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				finishIrregularEnrollment();
			}
		});
		btnFinish.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnFinish.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnFinish.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnFinish.setBackground(new Color(102, 40, 0));
			}
		});
		btnFinish.setText("Finish");
		btnFinish.setForeground(Color.WHITE);
		btnFinish.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnFinish.setBackground(new Color(91, 44, 0));
		btnFinish.setBounds(710, 611, 105, 31);
		panel_9_1.add(btnFinish);
		
		JLabel lblNoOfCourses = new JLabel("No. of Courses: ");
		lblNoOfCourses.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblNoOfCourses.setBackground(Color.WHITE);
		lblNoOfCourses.setBounds(500, 611, 111, 30);
		panel_9_1.add(lblNoOfCourses);
		
		lblNoOfCoursesValue = new JLabel("");
		lblNoOfCoursesValue.setFont(new Font("Bookman Old Style", Font.BOLD, 14));
		lblNoOfCoursesValue.setBackground(Color.WHITE);
		lblNoOfCoursesValue.setBounds(621, 611, 79, 30);
		panel_9_1.add(lblNoOfCoursesValue);
		
		JLabel lblNewLabel_2 = new JLabel("");
		lblNewLabel_2.setIcon(new ImageIcon(AdminPage.class.getResource("/images/campus-bg.jpg")));
		lblNewLabel_2.setBounds(0, 70, 160, 671);
		contentPane.add(lblNewLabel_2);
		loadES();
		loadIS();
		dashboardMetrics();
		loadDR();

	}
}
