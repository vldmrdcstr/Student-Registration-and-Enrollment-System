package sers.ui;

import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Graphics;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.print.PageFormat;
import java.awt.print.Printable;
import java.awt.print.PrinterException;
import java.awt.print.PrinterJob;
import java.sql.SQLException;
import java.util.Date;
import java.util.List;

import javax.swing.ImageIcon;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JSeparator;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ScrollPaneConstants;
import javax.swing.SwingConstants;
import javax.swing.border.EmptyBorder;
import javax.swing.border.EtchedBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;

import sers.model.Balance;
import sers.model.Course;
import sers.model.EnrolledCourse;
import sers.model.Enrollment;
import sers.model.Student;
import sers.model.Term;
import sers.model.TermChoice;
import sers.service.EnrollmentService;
import sers.service.GradeService;
import sers.service.PaymentService;
import sers.service.StudentService;
import sers.ui.parts.Dialogs;
import sers.ui.parts.HistoryDialog;
import sers.ui.parts.NextTermDialog;
import sers.ui.parts.RoundedButton;
import sers.ui.parts.RoundedPanel;
import sers.ui.parts.Tables;
import sers.ui.parts.TranscriptDialog;
import sers.util.Checks;
import sers.util.Names;

public class StudentPage extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private JTextField textField;
	private JTable tableEC;
	private JTable tableStudentFees;
	private JTextField textField_1;
	private JTextField textField_2;
	private JTextField textField_3;
	private JTextField textField_4;
	private JTextField textField_5;
	private JTextField textField_6;
	private JTextField textField_7;
	private JTable table_2;
	private JTextField textField_8;
	private JTextField textField_9;
	private JTextField textField_10;
	private JTextField textField_13;
	private JTextField tfEwalletAmount;
	JLayeredPane layeredPane, layeredPane_1;
	JPanel panel_4, panel_4_1, panel_4_2, panel_4_3, panel_4_4, panel_4_5, panel_5, panel_4_1_1, panel_4_2_1;
	JPanel panel_credit, panel_ewallet, panel_cash;
	JPanel panelBar, panelBar4, panelCOR;
	JLabel lblHome, lblHelpnSupp; 
	JLabel lblAmountCreditDebit; 
	JLabel lblAmountEwallet, lblPaymentStatus, lblStudIDCOR_1, lblNameCOR_1;
	JLabel lblFullName, lblStudID, lblCourseYr, lblType, lblCollege;
	JLabel lblDropProgram, lblDropSemester, lblDropCode, lblDropName, lblDropInstructor, lblDropUnits;
	JTextArea taReason;
	JScrollPane scrollPane_3;

	private Student student;
	private final List<Enrollment> semesters; // newest first
	private final Enrollment enrollment; // the semester on screen
	private List<EnrolledCourse> courses = List.of(); // the items behind the Enrolled Courses table
	private EnrolledCourse dropping; // the course on the drop form
	private RoundedButton btnProceed;
	private JTextField tfCreditAmount;
	private JPasswordField passwordField;
	private JTable tableSched;
	private JTable table_1;
	
	
	public void switchPanel(JPanel panel) {
		layeredPane.removeAll();
		layeredPane.add(panel);
		layeredPane.repaint();
		layeredPane.revalidate();
	}
	
	public void switchPaymentPanel(JPanel panel) {
		layeredPane_1.removeAll();
		layeredPane_1.add(panel);
		layeredPane_1.repaint();
		layeredPane_1.revalidate();
	}
	
	private void say(String message) {
		JOptionPane.showMessageDialog(this, message);
	}

	private void calculateAge() {
		int age = Checks.age(textField_4.getText());
		textField_5.setText(age < 0 ? "" : String.valueOf(age));
	}

	public static void printComponent(JComponent component) {
        PrinterJob printerJob = PrinterJob.getPrinterJob();
        printerJob.setJobName("Print Panel");

        printerJob.setPrintable(new Printable() {
            @Override
            public int print(Graphics graphics, PageFormat pageFormat, int pageIndex) throws PrinterException {
                if (pageIndex > 0) {
                    return NO_SUCH_PAGE; 
                }
                
                Graphics2D g2d = (Graphics2D) graphics;
                g2d.translate(pageFormat.getImageableX(), pageFormat.getImageableY());

                double scaleX = pageFormat.getImageableWidth() / component.getWidth();
                double scaleY = pageFormat.getImageableHeight() / component.getHeight();
                double scale = Math.min(scaleX, scaleY);
                g2d.scale(scale, scale);

                component.paint(g2d);

                return PAGE_EXISTS; 
            }
        });

        if (printerJob.printDialog()) {
            try {
                printerJob.print();
            } catch (PrinterException e) {
                e.printStackTrace();
            }
        }
    }
	
	private boolean attempt(Dialogs.Task task) {
		return Dialogs.attempt(this, task);
	}

	/** Opens the dashboard on the student's newest semester. */
	public static void open(Student student) throws SQLException {
		List<Enrollment> semesters = EnrollmentService.ofStudent(student.id());
		new StudentPage(student, semesters, semesters.get(0)).setVisible(true);
	}

	private void showSemester(Enrollment semester) {
		new StudentPage(student, semesters, semester).setVisible(true);
		dispose();
	}

	/** Fills the schedule, the course list, the assessment of fees and the certificate of registration. */
	public void loadCourses() {
		attempt(() -> {
			courses = EnrollmentService.courses(enrollment.id());
			List<EnrolledCourse> kept = courses.stream().filter(c -> !c.isDropped()).toList();
			Tables.fill(tableEC, courses, c -> new Object[] { c.course().code(), c.course().name(), c.course().yearLevel(),
					c.course().semester(), c.course().instructor(), c.course().units(), c.course().schedule(), c.status(),
					c.grade() == null ? "" : c.grade() });
			Tables.fill(tableSched, kept, c -> new Object[] { c.course().code(), c.course().name(), c.course().instructor(),
					c.course().day(), c.course().time(), c.course().room() });
			for (JTable table : List.of(tableStudentFees, table_1)) {
				Tables.fill(table, kept, c -> new Object[] { c.course().code(), c.course().name(), c.course().yearLevel(),
						c.course().units(), c.fee() });
			}
			// The certificate is printed as it looks on the screen, so every course has to fit without scrolling
			table_1.setRowHeight(Math.clamp(165 / Math.max(1, kept.size()), 15, 43));
		});
	}

	/** Refreshes the amount still owed everywhere it is shown. */
	public void loadBalance() {
		btnProceed.setEnabled(false);
		attempt(() -> {
			Balance balance = PaymentService.balance(enrollment.id());
			Tables.fill(table_2, List.of(balance), b -> new Object[] { b.paid(), PaymentService.MISCELLANEOUS, b.due() });
			lblAmountCreditDebit.setText(String.valueOf(balance.due()));
			lblAmountEwallet.setText(String.valueOf(balance.due()));
			btnProceed.setEnabled(balance.due() > 0 && enrollment.isEnrolled());

			String status;
			if (enrollment.isRejected()) {
				status = balance.refund() > 0 ? "REFUND OF " + balance.refund() + " DUE" : "NOT NEEDED";
			} else if (enrollment.isWaiting()) {
				status = "AFTER APPROVAL";
			} else if (balance.due() > 0) {
				status = "PENDING";
			} else {
				status = balance.refund() > 0 ? "OVERPAID BY " + balance.refund() : "COMPLETED!";
			}
			lblPaymentStatus.setText("PAYMENT STATUS: " + status);
		});
	}

	private void openProfileForm() {
		attempt(() -> {
			student = StudentService.find(student.studentID());
			textField_1.setText(student.firstName());
			textField_2.setText(student.middleName());
			textField_3.setText(student.lastName());
			textField_4.setText(student.birthDate());
			textField_6.setText(student.email());
			textField_7.setText(student.phone());
			switchPanel(panel_4_3);
		});
	}

	private void saveProfile() {
		Student typed = new Student(student.id(), student.studentID(), textField_1.getText().trim(), textField_2.getText().trim(),
				textField_3.getText().trim(), textField_4.getText().trim(), textField_6.getText().trim(), textField_7.getText().trim(),
				student.program());
		if (attempt(() -> StudentService.saveProfile(typed))) {
			student = typed;
			lblFullName.setText(student.lastFirst().toUpperCase());
			lblNameCOR_1.setText(student.lastFirst().toUpperCase());
			say("Information UPDATED successfully.");
			switchPanel(panel_4);
		}
	}

	private void openDropForm() {
		EnrolledCourse selected = Tables.selected(tableEC, courses);
		if (selected == null) {
			say("Please select a course first.");
			return;
		}
		attempt(() -> {
			EnrollmentService.checkCanDrop(selected.id());
			dropping = selected;
			Course course = selected.course();
			lblDropProgram.setText(course.program());
			lblDropSemester.setText(course.semester());
			lblDropCode.setText(course.code());
			lblDropName.setText(course.name());
			lblDropInstructor.setText(course.instructor());
			lblDropUnits.setText(String.valueOf(course.units()));
			taReason.setText("");
			switchPanel(panel_4_1_1);
		});
	}

	private void submitDropRequest() {
		if (attempt(() -> EnrollmentService.requestDrop(dropping.id(), taReason.getText()))) {
			loadCourses();
			say("Request submitted successfully.");
			switchPanel(panel_4_1);
		}
	}

	private void openCertificate() {
		if (enrollment.isEnrolled()) {
			switchPanel(panel_4_4);
		} else {
			say("Your Certificate of Registration will be ready once your enrollment is approved.");
		}
	}

	/** Pretend payment: card and account details are only checked for being filled in, never saved. */
	private void pay(String method, JTextField amountField, JTextField... details) {
		for (JTextField field : details) {
			if (field.getDocument().getLength() == 0) {
				say("Please input all text fields.");
				return;
			}
		}
		int[] due = new int[1];
		boolean paid = attempt(() -> due[0] = PaymentService.pay(enrollment.id(), Checks.amount(amountField.getText()), method));
		loadBalance();
		if (paid) {
			amountField.setText("");
			for (JTextField field : details) {
				field.setText("");
			}
			say("Payment successful!" + (due[0] > 0 ? " You still need to pay Php " + due[0] + "." : " Your fees are fully paid."));
			switchPanel(panel_4);
		}
	}

	/** Enrolls a returning student in the semester that is open now. */
	private void enrollAgain() {
		attempt(() -> {
			TermChoice choice = NextTermDialog.ask(this, EnrollmentService.nextTerm(student.id()));
			if (choice == null) {
				return;
			}
			EnrollmentService.enrollAgain(student.id(), choice.type(), choice.block());
			say("Your enrollment was submitted. Please wait for it to be approved.");
			open(student);
			dispose();
		});
	}

	/**
	 * Create the frame.
	 */
	public StudentPage(Student student, List<Enrollment> semesters, Enrollment enrollment) {
		this.student = student;
		this.semesters = semesters;
		this.enrollment = enrollment;
		String fullname = student.lastFirst();
		String studentID = student.studentID();
		String program = enrollment.program();
		String programYear = Names.programYear(program, enrollment.yearLevel());
		String semester = enrollment.term().semester();
		setIconImage(Toolkit.getDefaultToolkit().getImage(StudentPage.class.getResource("/images/logo.png")));
		setTitle("Frances University (Student Dashboard)");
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
		lblNewLabel_3.setIcon(new ImageIcon(StudentPage.class.getResource("/images/logo-small.png")));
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
		panel_3.setBounds(0, 65, 1184, 70);
		contentPane.add(panel_3);
		
		lblHome = new JLabel("Home");
		lblHome.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panelBar.setVisible(true);
				panelBar4.setVisible(false);
				switchPanel(panel_4);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblHome.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			}
		});
		lblHome.setHorizontalAlignment(SwingConstants.CENTER);
		lblHome.setForeground(Color.WHITE);
		lblHome.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblHome.setBackground(new Color(255, 255, 255));
		lblHome.setBounds(924, 5, 100, 60);
		panel_3.add(lblHome);
		
		lblHelpnSupp = new JLabel("Help and Support");
		lblHelpnSupp.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panelBar.setVisible(false);
				panelBar4.setVisible(true);
				switchPanel(panel_5);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblHelpnSupp.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
			}
		});
		lblHelpnSupp.setHorizontalAlignment(SwingConstants.CENTER);
		lblHelpnSupp.setForeground(Color.WHITE);
		lblHelpnSupp.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblHelpnSupp.setBackground(new Color(255, 255, 255));
		lblHelpnSupp.setBounds(1034, 5, 140, 60);
		panel_3.add(lblHelpnSupp);
		
		JLabel lblStudent = new JLabel("STUDENT DASHBOARD");
		lblStudent.setHorizontalAlignment(SwingConstants.CENTER);
		lblStudent.setForeground(Color.WHITE);
		lblStudent.setFont(new Font("Bookman Old Style", Font.BOLD, 12));
		lblStudent.setBackground(Color.WHITE);
		lblStudent.setBounds(0, 5, 201, 65);
		panel_3.add(lblStudent);
		
		panelBar = new JPanel();
		panelBar.setBackground(new Color(251, 220, 0));
		panelBar.setBounds(924, 65, 100, 5);
		panel_3.add(panelBar);
		
		panelBar4 = new JPanel();
		panelBar4.setBackground(new Color(251, 220, 0));
		panelBar4.setBounds(1034, 65, 140, 5);
		panelBar4.setVisible(false);
		panel_3.add(panelBar4);
		
		layeredPane = new JLayeredPane();
		layeredPane.setBounds(0, 135, 1184, 605);
		contentPane.add(layeredPane);
		layeredPane.setLayout(new CardLayout(0, 0));
		
		panel_4 = new JPanel();
		panel_4.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4, "name_249986041795100");
		panel_4.setLayout(null);
		
		RoundedPanel panel_9_4 = new RoundedPanel(20);
		panel_9_4.setLayout(null);
		panel_9_4.setBackground(new Color(161, 137, 131, 150));
		panel_9_4.setBounds(92, 22, 1000, 560);
		panel_4.add(panel_9_4);
		
		JLabel dashmetrics_lbl = new JLabel("STUDENT PROFILE");
		dashmetrics_lbl.setForeground(new Color(255, 255, 255));
		dashmetrics_lbl.setBounds(10, 11, 980, 30);
		panel_9_4.add(dashmetrics_lbl);
		dashmetrics_lbl.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl.setBackground(Color.WHITE);
		
		JSeparator separator = new JSeparator();
		separator.setBounds(20, 52, 960, 10);
		panel_9_4.add(separator);
		separator.setForeground(new Color(91, 44, 0));
		
		JSeparator separator_4 = new JSeparator();
		separator_4.setBounds(20, 249, 960, 10);
		panel_9_4.add(separator_4);
		separator_4.setForeground(new Color(91, 44, 0));
		
		JPanel panel_8 = new RoundedPanel(20);
		panel_8.setBounds(27, 70, 945, 165);
		panel_9_4.add(panel_8);
		panel_8.setBackground(new Color(255, 255, 255, 150));
		panel_8.setBorder(null);
		panel_8.setLayout(null);
		
		lblFullName = new JLabel(fullname.toUpperCase());
		lblFullName.setForeground(new Color(0, 0, 0));
		lblFullName.setBounds(30, 13, 300, 25);
		panel_8.add(lblFullName);
		lblFullName.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		
		lblStudID = new JLabel(studentID);
		lblStudID.setForeground(new Color(0, 0, 0));
		lblStudID.setBounds(30, 51, 300, 25);
		panel_8.add(lblStudID);
		lblStudID.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		
		JLabel lblSemester = new JLabel(semester.toUpperCase() + " AY " + enrollment.term().schoolYear());
		lblSemester.setForeground(new Color(0, 0, 0));
		lblSemester.setBounds(455, 13, 314, 25);
		panel_8.add(lblSemester);
		lblSemester.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		
		lblCourseYr = new JLabel(programYear.toUpperCase());
		lblCourseYr.setForeground(new Color(0, 0, 0));
		lblCourseYr.setBounds(455, 89, 417, 25);
		panel_8.add(lblCourseYr);
		lblCourseYr.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		
		JLabel lblEnrolled = new JLabel("ENROLLED");
		lblEnrolled.setForeground(new Color(0, 128, 0));
		if (enrollment.isRejected()) {
			lblEnrolled.setText("REJECTED");
			lblEnrolled.setForeground(new Color(178, 34, 34));
		} else if (enrollment.isWaiting()) {
			lblEnrolled.setText("PENDING");
			lblEnrolled.setForeground(new Color(184, 110, 0));
		}
		lblEnrolled.setBounds(455, 127, 132, 25);
		panel_8.add(lblEnrolled);
		
		if (enrollment.note() != null) {
			JLabel lblNote = new JLabel(enrollment.note());
			lblNote.setToolTipText(enrollment.note());
			lblNote.setFont(new Font("Bookman Old Style", Font.PLAIN, 13));
			lblNote.setBounds(570, 127, 360, 25);
			panel_8.add(lblNote);
		}
		
		if (semesters.size() > 1) {
			JComboBox<Term> cbSemesters = new JComboBox<>(semesters.stream().map(Enrollment::term).toArray(Term[]::new));
			cbSemesters.setSelectedIndex(semesters.indexOf(enrollment));
			cbSemesters.setFont(new Font("Tahoma", Font.PLAIN, 13));
			cbSemesters.setBounds(770, 14, 205, 26);
			cbSemesters.addActionListener(e -> showSemester(semesters.get(cbSemesters.getSelectedIndex())));
			panel_9_4.add(cbSemesters);
		}
		lblEnrolled.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		
		lblType = new JLabel(enrollment.type().toUpperCase());
		lblType.setForeground(new Color(0, 0, 0));
		lblType.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		lblType.setBounds(30, 127, 300, 25);
		panel_8.add(lblType);
		
		lblCollege = new JLabel("COLLEGE DEPARTMENT");
		lblCollege.setForeground(Color.BLACK);
		lblCollege.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		lblCollege.setBounds(455, 51, 480, 25);
		panel_8.add(lblCollege);
		
		JLabel lblBlock = new JLabel(enrollment.block());
		lblBlock.setForeground(Color.BLACK);
		lblBlock.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		lblBlock.setBounds(30, 89, 300, 25);
		panel_8.add(lblBlock);
		
		if(program.equals("Bachelor of Science in Computer Engineering")) {
			lblCollege.setText("COLLEGE OF ENGINEERING");
		}else if(program.equals("Bachelor of Science in Information Technology") || program.equals("Bachelor of Science in Computer Science")) {
			lblCollege.setText("COLLEGE OF INFORMATICS AND COMPUTING SCIENCES");
		}
		
		
		JPanel panel_9 = new RoundedPanel(20);
		panel_9.setBounds(25, 270, 300, 100);
		panel_9_4.add(panel_9);
		panel_9.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panel_9.setBackground(new Color(161, 137, 131, 150));
				
				openProfileForm();
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9.setBackground(new Color(161, 137, 131, 150));
		panel_9.setLayout(null);
		
		JLabel lblNewLabel_2 = new JLabel("");
		lblNewLabel_2.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/edit.png")));
		lblNewLabel_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2.setBounds(10, 11, 78, 78);
		panel_9.add(lblNewLabel_2);
		
		JLabel lblNewLabel_4 = new JLabel("Edit Profile");
		lblNewLabel_4.setForeground(new Color(255, 255, 255));
		lblNewLabel_4.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4.setBounds(105, 25, 185, 50);
		panel_9.add(lblNewLabel_4);
		
		JPanel panel_9_1 = new RoundedPanel(20);
		panel_9_1.setBounds(350, 270, 300, 100);
		panel_9_4.add(panel_9_1);
		panel_9_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panel_9_1.setBackground(new Color(161, 137, 131, 150));
				openCertificate();
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_1.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_1.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_1.setBackground(new Color(161, 137, 131, 150));
		panel_9_1.setLayout(null);
		
		JLabel lblNewLabel_4_1 = new JLabel("Certificate of Registration");
		lblNewLabel_4_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_1.setBounds(105, 25, 185, 50);
		panel_9_1.add(lblNewLabel_4_1);
		
		JLabel lblNewLabel_2_5_1 = new JLabel("");
		lblNewLabel_2_5_1.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/certificate.png")));
		lblNewLabel_2_5_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_5_1.setBounds(10, 11, 78, 78);
		panel_9_1.add(lblNewLabel_2_5_1);
		
		JPanel panel_9_2 = new RoundedPanel(20);
		panel_9_2.setBounds(675, 270, 300, 100);
		panel_9_4.add(panel_9_2);
		panel_9_2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panel_9_2.setBackground(new Color(161, 137, 131, 150));
				switchPanel(panel_4_5);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_2.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_2.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_2.setBackground(new Color(161, 137, 131, 150));
		panel_9_2.setLayout(null);
		
		JLabel lblNewLabel_2_2 = new JLabel("");
		lblNewLabel_2_2.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/schedule.png")));
		lblNewLabel_2_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_2.setBounds(10, 11, 78, 78);
		panel_9_2.add(lblNewLabel_2_2);
		
		JLabel lblNewLabel_4_2 = new JLabel("Schedule");
		lblNewLabel_4_2.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_2.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_2.setBounds(105, 25, 185, 50);
		panel_9_2.add(lblNewLabel_4_2);
		
		JPanel panel_9_5 = new RoundedPanel(20);
		panel_9_5.setBounds(25, 390, 300, 100);
		panel_9_4.add(panel_9_5);
		panel_9_5.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panel_9_5.setBackground(new Color(161, 137, 131, 150));
				switchPanel(panel_4_1);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_5.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_5.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_5.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_5.setBackground(new Color(161, 137, 131, 150));
		panel_9_5.setLayout(null);
		
		JLabel lblNewLabel_2_5 = new JLabel("");
		lblNewLabel_2_5.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/courses.png")));
		lblNewLabel_2_5.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_5.setBounds(10, 11, 78, 78);
		panel_9_5.add(lblNewLabel_2_5);
		
		JLabel lblNewLabel_4_5 = new JLabel("Courses and Grades");
		lblNewLabel_4_5.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_5.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_5.setBounds(105, 26, 185, 50);
		panel_9_5.add(lblNewLabel_4_5);
		
		JPanel panel_9_3 = new RoundedPanel(20);
		panel_9_3.setBounds(350, 390, 300, 100);
		panel_9_4.add(panel_9_3);
		panel_9_3.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				panel_9_3.setBackground(new Color(161, 137, 131, 150));
				switchPanel(panel_4_2);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_3.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_3.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_3.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_3.setBackground(new Color(161, 137, 131, 150));
		panel_9_3.setLayout(null);
		
		JLabel lblNewLabel_2_3 = new JLabel("");
		lblNewLabel_2_3.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/fees.png")));
		lblNewLabel_2_3.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_3.setBounds(10, 11, 78, 78);
		panel_9_3.add(lblNewLabel_2_3);
		
		JLabel lblNewLabel_4_3 = new JLabel("Assessment of Fees");
		lblNewLabel_4_3.setForeground(new Color(255, 255, 255));
		lblNewLabel_4_3.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_3.setBounds(105, 25, 185, 50);
		panel_9_3.add(lblNewLabel_4_3);
		
		JPanel panelNextTerm = new RoundedPanel(20);
		panelNextTerm.setBounds(675, 390, 300, 100);
		panelNextTerm.setBackground(new Color(161, 137, 131, 150));
		panelNextTerm.setLayout(null);
		panel_9_4.add(panelNextTerm);
		panelNextTerm.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				enrollAgain();
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panelNextTerm.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panelNextTerm.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panelNextTerm.setBackground(new Color(161, 137, 131, 150));
			}
		});
		
		JLabel lblNextTermIcon = new JLabel("");
		lblNextTermIcon.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/schedule.png")));
		lblNextTermIcon.setHorizontalAlignment(SwingConstants.CENTER);
		lblNextTermIcon.setBounds(10, 11, 78, 78);
		panelNextTerm.add(lblNextTermIcon);
		
		JLabel lblNextTerm = new JLabel("Enroll for New Semester");
		lblNextTerm.setForeground(new Color(255, 255, 255));
		lblNextTerm.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNextTerm.setBounds(105, 25, 185, 50);
		panelNextTerm.add(lblNextTerm);
		
		JSeparator separator_4_2 = new JSeparator();
		separator_4_2.setForeground(new Color(91, 44, 0));
		separator_4_2.setBounds(20, 510, 960, 10);
		panel_9_4.add(separator_4_2);
		
		panel_5 = new JPanel();
		panel_5.setLayout(null);
		panel_5.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_5, "name_249986060842500");
		
		JSeparator separator_2_1 = new JSeparator();
		separator_2_1.setForeground(new Color(91, 44, 0));
		separator_2_1.setBounds(20, 52, 1144, 10);
		panel_5.add(separator_2_1);
		
		JLabel dashmetrics_lbl_2_1 = new JLabel("HELP AND SUPPORT");
		dashmetrics_lbl_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_1.setBackground(Color.WHITE);
		dashmetrics_lbl_2_1.setBounds(10, 11, 1164, 30);
		panel_5.add(dashmetrics_lbl_2_1);
		
		RoundedPanel panel_9_4_1 = new RoundedPanel(20);
		panel_9_4_1.setLayout(null);
		panel_9_4_1.setBackground(new Color(161, 137, 131, 150));
		panel_9_4_1.setBounds(42, 73, 1100, 500);
		panel_5.add(panel_9_4_1);
		
		JLabel dashmetrics_lbl_3 = new JLabel("FAQs (Frequently Asked Questions)");
		dashmetrics_lbl_3.setForeground(Color.WHITE);
		dashmetrics_lbl_3.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3.setBackground(Color.WHITE);
		dashmetrics_lbl_3.setBounds(22, 11, 370, 30);
		panel_9_4_1.add(dashmetrics_lbl_3);
		
		JSeparator separator_3 = new JSeparator();
		separator_3.setForeground(new Color(91, 44, 0));
		separator_3.setBounds(22, 52, 1055, 10);
		panel_9_4_1.add(separator_3);
		
		JSeparator separator_4_1 = new JSeparator();
		separator_4_1.setForeground(new Color(91, 44, 0));
		separator_4_1.setBounds(22, 392, 1055, 10);
		panel_9_4_1.add(separator_4_1);
		
		JLabel dashmetrics_lbl_3_1 = new JLabel("Landlines");
		dashmetrics_lbl_3_1.setForeground(Color.WHITE);
		dashmetrics_lbl_3_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_3_1.setBackground(Color.WHITE);
		dashmetrics_lbl_3_1.setBounds(22, 351, 120, 30);
		panel_9_4_1.add(dashmetrics_lbl_3_1);
		
		JLabel lblNewLabel_5 = new JLabel("");
		lblNewLabel_5.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/telephone.png")));
		lblNewLabel_5.setBounds(132, 285, 35, 35);
		panel_9_4_1.add(lblNewLabel_5);
		
		JTextArea txtrWhatIs = new JTextArea();
		txtrWhatIs.setForeground(new Color(255, 255, 255));
		txtrWhatIs.setLineWrap(true);
		txtrWhatIs.setText("1. What is the Frances University Student Portal?\r\n\nIt’s an online platform where students can manage their academic info, view their profile, print schedules, access course lists, and check fee assessments.\r\n\r\n\r\n2. How can I update my contact information?\n\r\nGo to “Edit Profile” in your dashboard, update your details, and click “Confirm” to save changes.");
		txtrWhatIs.setFont(new Font("Tahoma", Font.PLAIN, 18));
		txtrWhatIs.setBackground(new Color(0, 0, 0, 0));
		txtrWhatIs.setBounds(32, 73, 508, 267);
		panel_9_4_1.add(txtrWhatIs);
		
		JTextArea txtrWhereCan = new JTextArea();
		txtrWhereCan.setLineWrap(true);
		txtrWhereCan.setText("3. Where can I find and pay my fees?\n\r\nView your fees under “Assessment of Fees” on your dashboard. Click “Pay” to complete the payment.\r\n\r\n\r\n4. What should I do if I forgot my password?\n\r\nClick “Forgot Password” on the login page, enter your student ID, and follow the steps to receive a verification code and eventually you'll receive your account credentials.");
		txtrWhereCan.setForeground(new Color(255, 255, 255));
		txtrWhereCan.setFont(new Font("Tahoma", Font.PLAIN, 18));
		txtrWhereCan.setBackground(new Color(0, 0, 0, 0));
		txtrWhereCan.setBounds(559, 73, 508, 267);
		panel_9_4_1.add(txtrWhereCan);
		
		JTextArea txtrWhatIs_1 = new JTextArea();
		txtrWhatIs_1.setText("(123) 456-7890\r\n(987) 654-3210\t\r\n(555) 123-4567");
		txtrWhatIs_1.setForeground(Color.WHITE);
		txtrWhatIs_1.setFont(new Font("Tahoma", Font.PLAIN, 18));
		txtrWhatIs_1.setBackground(new Color(0, 0, 0, 0));
		txtrWhatIs_1.setBounds(22, 413, 141, 76);
		panel_9_4_1.add(txtrWhatIs_1);
		
		JTextArea txtrWhatIs_1_1 = new JTextArea();
		txtrWhatIs_1_1.setText("(123) 456-7890\r\n(987) 654-3210\t\r\n(555) 123-4567");
		txtrWhatIs_1_1.setForeground(Color.WHITE);
		txtrWhatIs_1_1.setFont(new Font("Tahoma", Font.PLAIN, 18));
		txtrWhatIs_1_1.setBackground(new Color(0, 0, 0, 0));
		txtrWhatIs_1_1.setBounds(173, 413, 141, 76);
		panel_9_4_1.add(txtrWhatIs_1_1);
		
		panel_4_1 = new JPanel();
		panel_4_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				tableEC.clearSelection();
			}
		});
		panel_4_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_1, "name_249986082400600");
		panel_4_1.setLayout(null);
		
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
				switchPanel(panel_4);
			}
		});
		btnBack.setText("Back");
		btnBack.setForeground(Color.WHITE);
		btnBack.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack.setBackground(new Color(91, 44, 0));
		btnBack.setBounds(42, 73, 105, 31);
		panel_4_1.add(btnBack);
		
		JSeparator separator_1 = new JSeparator();
		separator_1.setForeground(new Color(91, 44, 0));
		separator_1.setBounds(20, 52, 1144, 10);
		panel_4_1.add(separator_1);
		
		JLabel dashmetrics_lbl_1 = new JLabel("ENROLLED COURSES");
		dashmetrics_lbl_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_1.setBackground(Color.WHITE);
		dashmetrics_lbl_1.setBounds(10, 11, 1144, 30);
		panel_4_1.add(dashmetrics_lbl_1);
		
		JScrollPane scrollPane = new JScrollPane();
		scrollPane.setBounds(42, 110, 1100, 460);
		panel_4_1.add(scrollPane);
		
		tableEC = new JTable();
		tableEC.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableEC.setFillsViewportHeight(true);
		tableEC.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Year Level", "Semester", "Instructor", "Units", "Schedule", "Course Status", "Grade"
			}
		));
		scrollPane.setViewportView(tableEC);
		
		textField = new JTextField();
		textField.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				Tables.search(tableEC, textField.getText());
			}
		});
		textField.setFont(new Font("Tahoma", Font.PLAIN, 14));
		textField.setColumns(10);
		textField.setBounds(827, 73, 200, 30);
		panel_4_1.add(textField);
		
		JLabel lblNewLabel_1 = new JLabel("SEARCH:");
		lblNewLabel_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_1.setBounds(746, 73, 71, 30);
		panel_4_1.add(lblNewLabel_1);
		
		RoundedButton btnDrop = new RoundedButton("Next");
		btnDrop.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnDrop.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnDrop.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnDrop.setBackground(new Color(102, 40, 0));
			}
		});
		btnDrop.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				openDropForm();
			}
		});
		btnDrop.setText("Drop");
		btnDrop.setForeground(Color.WHITE);
		btnDrop.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnDrop.setBackground(new Color(91, 44, 0));
		btnDrop.setBounds(1037, 73, 105, 31);
		panel_4_1.add(btnDrop);
		
		RoundedButton btnGrades = new RoundedButton("My Grades");
		btnGrades.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnGrades.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnGrades.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnGrades.setBackground(new Color(102, 40, 0));
			}
		});
		btnGrades.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				attempt(() -> TranscriptDialog.show(StudentPage.this, GradeService.history(student.id())));
			}
		});
		btnGrades.setForeground(Color.WHITE);
		btnGrades.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnGrades.setBackground(new Color(91, 44, 0));
		btnGrades.setBounds(157, 73, 125, 31);
		panel_4_1.add(btnGrades);
		
		JLabel lblECSemester = new JLabel(semester.toUpperCase());
		lblECSemester.setHorizontalAlignment(SwingConstants.CENTER);
		lblECSemester.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		lblECSemester.setBounds(300, 74, 300, 30);
		panel_4_1.add(lblECSemester);
		
		panel_4_2 = new JPanel();
		panel_4_2.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_2, "name_249986102340700");
		panel_4_2.setLayout(null);
		
		JSeparator separator_2 = new JSeparator();
		separator_2.setForeground(new Color(91, 44, 0));
		separator_2.setBounds(20, 52, 1144, 10);
		panel_4_2.add(separator_2);
		
		JLabel dashmetrics_lbl_2 = new JLabel("ASSESSMENT OF FEES");
		dashmetrics_lbl_2.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2.setBackground(Color.WHITE);
		dashmetrics_lbl_2.setBounds(10, 11, 1164, 30);
		panel_4_2.add(dashmetrics_lbl_2);
		
		JScrollPane scrollPane_1 = new JScrollPane();
		scrollPane_1.setBounds(42, 110, 1100, 380);
		panel_4_2.add(scrollPane_1);
		
		tableStudentFees = new JTable();
		tableStudentFees.setRowSelectionAllowed(false);
		tableStudentFees.setFillsViewportHeight(true);
		tableStudentFees.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableStudentFees.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Year Level", "Units", "Fees (Php)"
			}
		));
		scrollPane_1.setViewportView(tableStudentFees);
		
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
				switchPanel(panel_4);
			}
		});
		btnBack_1.setText("Back");
		btnBack_1.setForeground(Color.WHITE);
		btnBack_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_1.setBackground(new Color(91, 44, 0));
		btnBack_1.setBounds(42, 73, 105, 31);
		panel_4_2.add(btnBack_1);
		
		RoundedButton btnHistory = new RoundedButton("Payment History");
		btnHistory.addActionListener(e -> attempt(() -> HistoryDialog.show(this, PaymentService.history(student.id()))));
		btnHistory.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		btnHistory.setForeground(Color.WHITE);
		btnHistory.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnHistory.setBackground(new Color(91, 44, 0));
		btnHistory.setBounds(732, 73, 200, 31);
		panel_4_2.add(btnHistory);
		
		btnProceed = new RoundedButton("Next");
		btnProceed.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnProceed.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnProceed.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnProceed.setBackground(new Color(102, 40, 0));
			}
		});
		btnProceed.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_4_2_1);
			}
		});
		btnProceed.setText("Proceed with Payment");
		btnProceed.setForeground(Color.WHITE);
		btnProceed.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnProceed.setBackground(new Color(91, 44, 0));
		btnProceed.setBounds(942, 73, 200, 31);
		panel_4_2.add(btnProceed);
		
		JScrollPane scrollPane_2 = new JScrollPane();
		scrollPane_2.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
		scrollPane_2.setBounds(42, 489, 1100, 86);
		panel_4_2.add(scrollPane_2);
		
		table_2 = new JTable();
		table_2.setRowSelectionAllowed(false);
		table_2.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Paid So Far (Php)", "Miscellaneous Fees (Php)", "Still to Pay (Php)"
			}
		));
		table_2.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		table_2.setFillsViewportHeight(true);
		scrollPane_2.setViewportView(table_2);
		
		lblPaymentStatus = new JLabel("PAYMENT STATUS:");
		lblPaymentStatus.setHorizontalAlignment(SwingConstants.LEFT);
		lblPaymentStatus.setFont(new Font("Bookman Old Style", Font.BOLD, 15));
		lblPaymentStatus.setBounds(180, 73, 344, 30);
		panel_4_2.add(lblPaymentStatus);
		
		panel_4_3 = new JPanel();
		panel_4_3.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_3, "name_249986122957800");
		panel_4_3.setLayout(null);
		
		JLabel dashmetrics_lbl_2_2 = new JLabel("EDIT PROFILE");
		dashmetrics_lbl_2_2.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_2.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_2.setBackground(Color.WHITE);
		dashmetrics_lbl_2_2.setBounds(10, 11, 1164, 30);
		panel_4_3.add(dashmetrics_lbl_2_2);
		
		JSeparator separator_2_2 = new JSeparator();
		separator_2_2.setForeground(new Color(91, 44, 0));
		separator_2_2.setBounds(20, 52, 1144, 10);
		panel_4_3.add(separator_2_2);
		
		RoundedPanel panel_10_1_1 = new RoundedPanel(20);
		panel_10_1_1.setLayout(null);
		panel_10_1_1.setBackground(new Color(161, 137, 131, 150));
		panel_10_1_1.setBounds(142, 73, 900, 465);
		panel_4_3.add(panel_10_1_1);
		
		RoundedButton btnBack_3 = new RoundedButton("Next");
		btnBack_3.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_4);
			}
		});
		btnBack_3.setText("Back");
		btnBack_3.setForeground(Color.WHITE);
		btnBack_3.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3.setBackground(new Color(91, 44, 0));
		btnBack_3.setBounds(10, 423, 105, 31);
		panel_10_1_1.add(btnBack_3);
		
		JSeparator separator_3_3_1_1 = new JSeparator();
		separator_3_3_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1.setBounds(10, 402, 880, 10);
		panel_10_1_1.add(separator_3_3_1_1);
		
		JLabel dashmetrics_lbl_4_1 = new JLabel("PERSONAL INFORMATION");
		dashmetrics_lbl_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1.setBounds(10, 11, 880, 30);
		panel_10_1_1.add(dashmetrics_lbl_4_1);
		
		JSeparator separator_3_3_2 = new JSeparator();
		separator_3_3_2.setForeground(new Color(91, 44, 0));
		separator_3_3_2.setBounds(10, 52, 880, 10);
		panel_10_1_1.add(separator_3_3_2);
		
		JLabel lblNewLabel_4_1_2 = new JLabel("Full Name:");
		lblNewLabel_4_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2.setBounds(44, 120, 105, 30);
		panel_10_1_1.add(lblNewLabel_4_1_2);
		
		textField_1 = new JTextField();
		textField_1.setForeground(Color.BLACK);
		textField_1.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_1.setColumns(10);
		textField_1.setBounds(159, 121, 220, 30);
		panel_10_1_1.add(textField_1);
		
		textField_2 = new JTextField();
		textField_2.setForeground(Color.BLACK);
		textField_2.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_2.setColumns(10);
		textField_2.setBounds(389, 121, 220, 30);
		panel_10_1_1.add(textField_2);
		
		textField_3 = new JTextField();
		textField_3.setForeground(Color.BLACK);
		textField_3.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_3.setColumns(10);
		textField_3.setBounds(619, 121, 220, 30);
		panel_10_1_1.add(textField_3);
		
		JLabel lblNewLabel_4_1_2_1 = new JLabel("Date of Birth:");
		lblNewLabel_4_1_2_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1.setBounds(53, 195, 118, 30);
		panel_10_1_1.add(lblNewLabel_4_1_2_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2 = new JLabel("First Name");
		lblNewLabel_4_1_1_1_1_1_1_1_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2.setBounds(159, 162, 220, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_1 = new JLabel("Middle Name");
		lblNewLabel_4_1_1_1_1_1_1_1_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_1.setBounds(389, 162, 220, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_1_1 = new JLabel("Last Name");
		lblNewLabel_4_1_1_1_1_1_1_1_2_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_1_1.setBounds(619, 162, 220, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2_1_1);
		
		textField_4 = new JTextField();
		textField_4.getDocument().addDocumentListener(new DocumentListener() {
	            @Override
	            public void insertUpdate(DocumentEvent e) {
	                calculateAge();
	            }
	            @Override
	            public void removeUpdate(DocumentEvent e) {
	                calculateAge();
	            }
	            @Override
	            public void changedUpdate(DocumentEvent e) {
	                calculateAge();
	            }
	        });
		textField_4.setForeground(Color.BLACK);
		textField_4.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_4.setColumns(10);
		textField_4.setBounds(181, 195, 220, 30);
		panel_10_1_1.add(textField_4);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_2 = new JLabel("MM/dd/yyyy");
		lblNewLabel_4_1_1_1_1_1_1_1_2_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_2.setBounds(181, 236, 220, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2_2);
		
		JLabel lblNewLabel_4_1_2_1_1 = new JLabel("Age:");
		lblNewLabel_4_1_2_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_2_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_1.setBounds(411, 195, 50, 30);
		panel_10_1_1.add(lblNewLabel_4_1_2_1_1);
		
		textField_5 = new JTextField();
		textField_5.setEditable(false);
		textField_5.setForeground(Color.BLACK);
		textField_5.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_5.setColumns(10);
		textField_5.setBounds(471, 196, 138, 30);
		panel_10_1_1.add(textField_5);
		
		JLabel lblNewLabel_4_1_2_1_2 = new JLabel("Contact Information:");
		lblNewLabel_4_1_2_1_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_4_1_2_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_2.setBounds(30, 267, 200, 30);
		panel_10_1_1.add(lblNewLabel_4_1_2_1_2);
		
		textField_6 = new JTextField();
		textField_6.setForeground(Color.BLACK);
		textField_6.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_6.setColumns(10);
		textField_6.setBounds(240, 268, 299, 30);
		panel_10_1_1.add(textField_6);
		
		textField_7 = new JTextField();
		textField_7.setForeground(Color.BLACK);
		textField_7.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_7.setColumns(10);
		textField_7.setBounds(549, 268, 290, 30);
		panel_10_1_1.add(textField_7);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_3 = new JLabel("Email");
		lblNewLabel_4_1_1_1_1_1_1_1_2_3.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_3.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_3.setBounds(240, 309, 299, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2_3);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_3_1 = new JLabel("Phone Number");
		lblNewLabel_4_1_1_1_1_1_1_1_2_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_3_1.setBounds(549, 309, 290, 20);
		panel_10_1_1.add(lblNewLabel_4_1_1_1_1_1_1_1_2_3_1);
		
		RoundedButton btnConfirm = new RoundedButton("Next");
		btnConfirm.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnConfirm.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnConfirm.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnConfirm.setBackground(new Color(102, 40, 0));
			}
		});
		btnConfirm.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				saveProfile();
			}
		});
		btnConfirm.setText("Confirm");
		btnConfirm.setForeground(Color.WHITE);
		btnConfirm.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnConfirm.setBackground(new Color(91, 44, 0));
		btnConfirm.setBounds(785, 423, 105, 31);
		panel_10_1_1.add(btnConfirm);
		
		panel_4_4 = new JPanel();
		panel_4_4.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_4, "name_249986143232700");
		panel_4_4.setLayout(null);
		
		JLabel dashmetrics_lbl_2_3 = new JLabel("CERTIFICATE OF REGISTRATION");
		dashmetrics_lbl_2_3.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_3.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_3.setBackground(Color.WHITE);
		dashmetrics_lbl_2_3.setBounds(10, 11, 1164, 30);
		panel_4_4.add(dashmetrics_lbl_2_3);
		
		JSeparator separator_2_3 = new JSeparator();
		separator_2_3.setForeground(new Color(91, 44, 0));
		separator_2_3.setBounds(20, 52, 1144, 10);
		panel_4_4.add(separator_2_3);
		
		panelCOR = new JPanel();
		panelCOR.setBackground(new Color(255, 255, 255));
		panelCOR.setBounds(30, 73, 1120, 469);
		panel_4_4.add(panelCOR);
		panelCOR.setLayout(null);
		
		JLabel lblNewLabel_3_2 = new JLabel("");
		lblNewLabel_3_2.setIcon(new ImageIcon(StudentPage.class.getResource("/images/logo-small.png")));
		lblNewLabel_3_2.setBounds(419, 11, 55, 55);
		panelCOR.add(lblNewLabel_3_2);
		
		JLabel lblGColleges_1 = new JLabel("Frances University");
		lblGColleges_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblGColleges_1.setForeground(new Color(0, 0, 0));
		lblGColleges_1.setFont(new Font("Book Antiqua", Font.PLAIN, 22));
		lblGColleges_1.setBounds(476, 11, 190, 37);
		panelCOR.add(lblGColleges_1);
		
		JLabel lblNewLabel_3_1_1 = new JLabel("Institute of Technology");
		lblNewLabel_3_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_1.setForeground(new Color(0, 0, 0));
		lblNewLabel_3_1_1.setFont(new Font("Bahnschrift", Font.PLAIN, 13));
		lblNewLabel_3_1_1.setBounds(476, 42, 160, 25);
		panelCOR.add(lblNewLabel_3_1_1);
		
		JSeparator separator_2_3_2 = new JSeparator();
		separator_2_3_2.setForeground(new Color(91, 44, 0));
		separator_2_3_2.setBounds(10, 77, 1100, 10);
		panelCOR.add(separator_2_3_2);
		
		JLabel lblGColleges_1_1 = new JLabel(lblEnrolled.getText());
		lblGColleges_1_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblGColleges_1_1.setForeground(new Color(0, 0, 255));
		lblGColleges_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 40));
		lblGColleges_1_1.setBounds(30, 398, 299, 60);
		panelCOR.add(lblGColleges_1_1);
		
		JLabel lblStudIDCOR = new JLabel("STUDENT ID: ");
		lblStudIDCOR.setHorizontalAlignment(SwingConstants.LEFT);
		lblStudIDCOR.setForeground(Color.BLACK);
		lblStudIDCOR.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblStudIDCOR.setBounds(30, 131, 111, 25);
		panelCOR.add(lblStudIDCOR);
		
		JLabel lblNameCOR = new JLabel("NAME:");
		lblNameCOR.setHorizontalAlignment(SwingConstants.LEFT);
		lblNameCOR.setForeground(Color.BLACK);
		lblNameCOR.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblNameCOR.setBounds(30, 167, 111, 25);
		panelCOR.add(lblNameCOR);
		
		JLabel lblCertificateOfRegistration = new JLabel("CERTIFICATE OF REGISTRATION");
		lblCertificateOfRegistration.setHorizontalAlignment(SwingConstants.CENTER);
		lblCertificateOfRegistration.setForeground(Color.BLACK);
		lblCertificateOfRegistration.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblCertificateOfRegistration.setBounds(392, 95, 335, 25);
		panelCOR.add(lblCertificateOfRegistration);
		
		lblStudIDCOR_1 = new JLabel(studentID);
		lblStudIDCOR_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblStudIDCOR_1.setForeground(Color.BLACK);
		lblStudIDCOR_1.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblStudIDCOR_1.setBounds(151, 131, 270, 25);
		panelCOR.add(lblStudIDCOR_1);
		
		lblNameCOR_1 = new JLabel(fullname.toUpperCase());
		lblNameCOR_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblNameCOR_1.setForeground(Color.BLACK);
		lblNameCOR_1.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblNameCOR_1.setBounds(151, 167, 270, 25);
		panelCOR.add(lblNameCOR_1);
		
		JLabel lblProgram = new JLabel("PROGRAM:");
		lblProgram.setHorizontalAlignment(SwingConstants.LEFT);
		lblProgram.setForeground(Color.BLACK);
		lblProgram.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblProgram.setBounds(560, 131, 111, 25);
		panelCOR.add(lblProgram);
		
		JLabel lblSemester_1 = new JLabel("SEMESTER:");
		lblSemester_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblSemester_1.setForeground(Color.BLACK);
		lblSemester_1.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblSemester_1.setBounds(560, 167, 111, 25);
		panelCOR.add(lblSemester_1);
		
		JLabel lblNameCOR_1_1 = new JLabel(enrollment.term().toString().toUpperCase());
		lblNameCOR_1_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblNameCOR_1_1.setForeground(Color.BLACK);
		lblNameCOR_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblNameCOR_1_1.setBounds(675, 167, 435, 25);
		panelCOR.add(lblNameCOR_1_1);
		
		JLabel lblStudIDCOR_1_1 = new JLabel(programYear.toUpperCase());
		lblStudIDCOR_1_1.setHorizontalAlignment(SwingConstants.LEFT);
		lblStudIDCOR_1_1.setForeground(Color.BLACK);
		lblStudIDCOR_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 16));
		lblStudIDCOR_1_1.setBounds(675, 131, 435, 25);
		panelCOR.add(lblStudIDCOR_1_1);
		
		JScrollPane scrollPane_4 = new JScrollPane();
		scrollPane_4.setBounds(30, 203, 1056, 188);
		panelCOR.add(scrollPane_4);
		
		table_1 = new JTable();
		table_1.setFont(new Font("Tahoma", Font.PLAIN, 13));
		table_1.setShowHorizontalLines(false);
		table_1.setShowVerticalLines(false);
		table_1.setFillsViewportHeight(true);
		scrollPane_4.setViewportView(table_1);
		table_1.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Year Level", "Units", "Fees"
			}
		));
		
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
				switchPanel(panel_4);
			}
		});
		btnBack_1_1.setText("Back");
		btnBack_1_1.setForeground(Color.WHITE);
		btnBack_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_1_1.setBackground(new Color(91, 44, 0));
		btnBack_1_1.setBounds(40, 553, 105, 31);
		panel_4_4.add(btnBack_1_1);
		
		JLabel lblNewLabel = new JLabel("");
		lblNewLabel.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/print.png")));
		lblNewLabel.setBounds(1041, 555, 35, 35);
		panel_4_4.add(lblNewLabel);
		
		RoundedButton btnPrint = new RoundedButton("Next");
		btnPrint.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPrint.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPrint.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPrint.setBackground(new Color(102, 40, 0));
			}
		});
		btnPrint.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				printComponent(panelCOR);
			}
		});
		btnPrint.setHorizontalAlignment(SwingConstants.TRAILING);
		btnPrint.setText("Print");
		btnPrint.setForeground(Color.WHITE);
		btnPrint.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPrint.setBackground(new Color(91, 44, 0));
		btnPrint.setBounds(1030, 553, 105, 41);
		panel_4_4.add(btnPrint);
		
		panel_4_5 = new JPanel();
		panel_4_5.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_5, "name_249986163752800");
		panel_4_5.setLayout(null);
		
		JSeparator separator_2_3_1 = new JSeparator();
		separator_2_3_1.setForeground(new Color(91, 44, 0));
		separator_2_3_1.setBounds(20, 52, 1144, 10);
		panel_4_5.add(separator_2_3_1);
		
		JLabel dashmetrics_lbl_2_3_1 = new JLabel("CLASS SCHEDULE");
		dashmetrics_lbl_2_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_3_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_3_1.setBackground(Color.WHITE);
		dashmetrics_lbl_2_3_1.setBounds(10, 11, 1164, 30);
		panel_4_5.add(dashmetrics_lbl_2_3_1);
		
		RoundedButton btnBack_2 = new RoundedButton("Next");
		btnBack_2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_2.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_2.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_4);
			}
		});
		btnBack_2.setText("Back");
		btnBack_2.setForeground(Color.WHITE);
		btnBack_2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_2.setBackground(new Color(91, 44, 0));
		btnBack_2.setBounds(40, 544, 105, 31);
		panel_4_5.add(btnBack_2);
		
		JLabel lblNewLabel_6 = new JLabel("");
		lblNewLabel_6.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/print.png")));
		lblNewLabel_6.setBounds(1043, 547, 35, 35);
		panel_4_5.add(lblNewLabel_6);
		
		RoundedButton btnPrint_1 = new RoundedButton("Next");
		btnPrint_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPrint_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPrint_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPrint_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnPrint_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				printComponent(scrollPane_3);
			}
		});
		btnPrint_1.setText("Print");
		btnPrint_1.setHorizontalAlignment(SwingConstants.TRAILING);
		btnPrint_1.setForeground(Color.WHITE);
		btnPrint_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPrint_1.setBackground(new Color(91, 44, 0));
		btnPrint_1.setBounds(1030, 544, 105, 41);
		panel_4_5.add(btnPrint_1);
		
		scrollPane_3 = new JScrollPane();
		scrollPane_3.setBounds(42, 73, 1099, 460);
		panel_4_5.add(scrollPane_3);
		
		tableSched = new JTable();
		tableSched.setRowSelectionAllowed(false);
		tableSched.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "CourseName", "Instructor", "Day", "Time", "Room"
			}
		));
		tableSched.setFillsViewportHeight(true);
		scrollPane_3.setViewportView(tableSched);
		
		panel_4_1_1 = new JPanel();
		panel_4_1_1.setLayout(null);
		panel_4_1_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_1_1, "name_249986184438700");
		
		JSeparator separator_1_1 = new JSeparator();
		separator_1_1.setForeground(new Color(91, 44, 0));
		separator_1_1.setBounds(20, 52, 1144, 10);
		panel_4_1_1.add(separator_1_1);
		
		JLabel dashmetrics_lbl_1_1 = new JLabel("COURSE TO BE DROPPED");
		dashmetrics_lbl_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_1_1.setBackground(Color.WHITE);
		dashmetrics_lbl_1_1.setBounds(10, 11, 1164, 30);
		panel_4_1_1.add(dashmetrics_lbl_1_1);
		
		RoundedPanel panel_10_1_1_1 = new RoundedPanel(20);
		panel_10_1_1_1.setLayout(null);
		panel_10_1_1_1.setBackground(new Color(161, 137, 131, 150));
		panel_10_1_1_1.setBounds(107, 80, 970, 465);
		panel_4_1_1.add(panel_10_1_1_1);
		
		RoundedButton btnBack_3_1 = new RoundedButton("Next");
		btnBack_3_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_4_1);
			}
		});
		btnBack_3_1.setText("Back");
		btnBack_3_1.setForeground(Color.WHITE);
		btnBack_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3_1.setBackground(new Color(91, 44, 0));
		btnBack_3_1.setBounds(10, 423, 105, 31);
		panel_10_1_1_1.add(btnBack_3_1);
		
		JSeparator separator_3_3_1_1_1 = new JSeparator();
		separator_3_3_1_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1_1.setBounds(10, 402, 950, 10);
		panel_10_1_1_1.add(separator_3_3_1_1_1);
		
		JLabel dashmetrics_lbl_4_1_1 = new JLabel("COURSE INFORMATION");
		dashmetrics_lbl_4_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1_1.setBounds(10, 11, 950, 30);
		panel_10_1_1_1.add(dashmetrics_lbl_4_1_1);
		
		JSeparator separator_3_3_2_1 = new JSeparator();
		separator_3_3_2_1.setForeground(new Color(91, 44, 0));
		separator_3_3_2_1.setBounds(10, 52, 950, 10);
		panel_10_1_1_1.add(separator_3_3_2_1);
		
		JLabel lblNewLabel_4_1_2_2 = new JLabel("Course Code: ");
		lblNewLabel_4_1_2_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_2.setBounds(45, 195, 116, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_2);
		
		JLabel lblNewLabel_4_1_2_1_3 = new JLabel("Course Name: ");
		lblNewLabel_4_1_2_1_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_3.setBounds(45, 236, 122, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_1_3);
		
		JLabel lblNewLabel_4_1_2_1_2_1 = new JLabel("Instructor: ");
		lblNewLabel_4_1_2_1_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_2_1.setBounds(45, 277, 91, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_1_2_1);
		
		RoundedButton btnSubmit = new RoundedButton("Next");
		btnSubmit.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnSubmit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnSubmit.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnSubmit.setBackground(new Color(102, 40, 0));
			}
		});
		btnSubmit.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				submitDropRequest();
			}
		});
		btnSubmit.setText("Submit");
		btnSubmit.setForeground(Color.WHITE);
		btnSubmit.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit.setBackground(new Color(91, 44, 0));
		btnSubmit.setBounds(855, 423, 105, 31);
		panel_10_1_1_1.add(btnSubmit);
		
		JLabel lblNewLabel_4_1_2_1_2_1_1 = new JLabel("Units: ");
		lblNewLabel_4_1_2_1_2_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_2_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_2_1_1.setBounds(45, 318, 55, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_1_2_1_1);
		
		JLabel lblNewLabel_4_1_2_2_1 = new JLabel("Program: ");
		lblNewLabel_4_1_2_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_2_1.setBounds(45, 113, 80, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_2_1);
		
		JLabel lblNewLabel_4_1_2_2_1_1 = new JLabel("Reason for Dropping:");
		lblNewLabel_4_1_2_2_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_2_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_2_1_1.setBounds(570, 90, 200, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_2_1_1);
		
		taReason = new JTextArea();
		taReason.setFont(new Font("Monospaced", Font.PLAIN, 16));
		taReason.setWrapStyleWord(true);
		taReason.setLineWrap(true);
		taReason.setBounds(570, 131, 370, 240);
		panel_10_1_1_1.add(taReason);
		
		JLabel lblNewLabel_4_1_2_1_2_1_2 = new JLabel("Semester:");
		lblNewLabel_4_1_2_1_2_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_1_2_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_1_2_1_2.setBounds(45, 154, 85, 30);
		panel_10_1_1_1.add(lblNewLabel_4_1_2_1_2_1_2);
		
		lblDropProgram = new JLabel("");
		lblDropProgram.setForeground(new Color(255, 255, 255));
		lblDropProgram.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropProgram.setBounds(135, 113, 425, 30);
		panel_10_1_1_1.add(lblDropProgram);
		
		lblDropSemester = new JLabel("");
		lblDropSemester.setForeground(new Color(255, 255, 255));
		lblDropSemester.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropSemester.setBounds(140, 154, 420, 30);
		panel_10_1_1_1.add(lblDropSemester);
		
		lblDropCode = new JLabel("");
		lblDropCode.setForeground(new Color(255, 255, 255));
		lblDropCode.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropCode.setBounds(171, 195, 389, 30);
		panel_10_1_1_1.add(lblDropCode);
		
		lblDropName = new JLabel("");
		lblDropName.setForeground(new Color(255, 255, 255));
		lblDropName.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropName.setBounds(177, 236, 383, 30);
		panel_10_1_1_1.add(lblDropName);
		
		lblDropInstructor = new JLabel("");
		lblDropInstructor.setForeground(new Color(255, 255, 255));
		lblDropInstructor.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropInstructor.setBounds(146, 277, 414, 30);
		panel_10_1_1_1.add(lblDropInstructor);
		
		lblDropUnits = new JLabel("");
		lblDropUnits.setForeground(new Color(255, 255, 255));
		lblDropUnits.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblDropUnits.setBounds(110, 318, 450, 30);
		panel_10_1_1_1.add(lblDropUnits);
		
		panel_4_2_1 = new JPanel();
		panel_4_2_1.setLayout(null);
		panel_4_2_1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_4_2_1, "name_249986205195800");
		
		JSeparator separator_2_4 = new JSeparator();
		separator_2_4.setForeground(new Color(91, 44, 0));
		separator_2_4.setBounds(20, 52, 1144, 10);
		panel_4_2_1.add(separator_2_4);
		
		JLabel dashmetrics_lbl_2_4 = new JLabel("PAYMENT OPTION");
		dashmetrics_lbl_2_4.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_2_4.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_2_4.setBackground(Color.WHITE);
		dashmetrics_lbl_2_4.setBounds(10, 11, 1164, 30);
		panel_4_2_1.add(dashmetrics_lbl_2_4);
		
		layeredPane_1 = new JLayeredPane();
		layeredPane_1.setBounds(167, 73, 850, 500);
		panel_4_2_1.add(layeredPane_1);
		layeredPane_1.setLayout(new CardLayout(0, 0));
		
		RoundedPanel panel_10_1 = new RoundedPanel(20);
		panel_10_1.setLayout(null);
		panel_10_1.setBackground(new Color(161, 137, 131, 150));
		layeredPane_1.add(panel_10_1, "name_1230316055176100");
		
		RoundedButton btnBack_3_1_1 = new RoundedButton("Next");
		btnBack_3_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3_1_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3_1_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPanel(panel_4_2);
			}
		});
		btnBack_3_1_1.setText("Cancel");
		btnBack_3_1_1.setForeground(Color.WHITE);
		btnBack_3_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3_1_1.setBackground(new Color(91, 44, 0));
		btnBack_3_1_1.setBounds(22, 458, 105, 31);
		panel_10_1.add(btnBack_3_1_1);
		
		JSeparator separator_3_3_1_1_1_1 = new JSeparator();
		separator_3_3_1_1_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1_1_1.setBounds(12, 437, 828, 10);
		panel_10_1.add(separator_3_3_1_1_1_1);
		
		JLabel dashmetrics_lbl_4_1_1_1 = new JLabel("MODE OF PAYMENT");
		dashmetrics_lbl_4_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1_1_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1_1_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1.setBounds(5, 11, 835, 30);
		panel_10_1.add(dashmetrics_lbl_4_1_1_1);
		
		JSeparator separator_3_3_2_1_1 = new JSeparator();
		separator_3_3_2_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_2_1_1.setBounds(12, 52, 825, 10);
		panel_10_1.add(separator_3_3_2_1_1);
		
		RoundedButton btnSubmit_1 = new RoundedButton("Next");
		btnSubmit_1.setText("Submit");
		btnSubmit_1.setForeground(Color.WHITE);
		btnSubmit_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit_1.setBackground(new Color(91, 44, 0));
		btnSubmit_1.setBounds(855, 458, 105, 31);
		panel_10_1.add(btnSubmit_1);
		
		RoundedPanel panel_9_6 = new RoundedPanel(20);
		panel_9_6.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPaymentPanel(panel_credit);
				panel_9_6.setBackground(new Color(161, 137, 131, 150));
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_6.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_6.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_6.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_6.setLayout(null);
		panel_9_6.setBackground(new Color(161, 137, 131, 150));
		panel_9_6.setBounds(43, 200, 225, 100);
		panel_10_1.add(panel_9_6);
		
		JLabel lblNewLabel_2_1 = new JLabel("");
		lblNewLabel_2_1.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/credit-card.png")));
		lblNewLabel_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_1.setBounds(10, 11, 78, 78);
		panel_9_6.add(lblNewLabel_2_1);
		
		JLabel lblNewLabel_4_4 = new JLabel("Credit/Debit");
		lblNewLabel_4_4.setForeground(Color.WHITE);
		lblNewLabel_4_4.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_4.setBounds(105, 25, 110, 50);
		panel_9_6.add(lblNewLabel_4_4);
		
		RoundedPanel panel_9_6_1 = new RoundedPanel(20);
		panel_9_6_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPaymentPanel(panel_ewallet);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_6_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_6_1.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_6_1.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_6_1.setLayout(null);
		panel_9_6_1.setBackground(new Color(161, 137, 131, 150));
		panel_9_6_1.setBounds(311, 200, 225, 100);
		panel_10_1.add(panel_9_6_1);
		
		JLabel lblNewLabel_2_1_1 = new JLabel("");
		lblNewLabel_2_1_1.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/ewallet.png")));
		lblNewLabel_2_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_1_1.setBounds(10, 11, 78, 78);
		panel_9_6_1.add(lblNewLabel_2_1_1);
		
		JLabel lblNewLabel_4_4_1 = new JLabel("e-wallet");
		lblNewLabel_4_4_1.setForeground(Color.WHITE);
		lblNewLabel_4_4_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_4_1.setBounds(105, 25, 110, 50);
		panel_9_6_1.add(lblNewLabel_4_4_1);
		
		RoundedPanel panel_9_6_1_1 = new RoundedPanel(20);
		panel_9_6_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPaymentPanel(panel_cash);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				panel_9_6_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				panel_9_6_1_1.setBackground(new Color(161, 137, 131, 250));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				panel_9_6_1_1.setBackground(new Color(161, 137, 131, 150));
			}
		});
		panel_9_6_1_1.setLayout(null);
		panel_9_6_1_1.setBackground(new Color(161, 137, 131, 150));
		panel_9_6_1_1.setBounds(579, 200, 225, 100);
		panel_10_1.add(panel_9_6_1_1);
		
		JLabel lblNewLabel_2_1_1_1 = new JLabel("");
		lblNewLabel_2_1_1_1.setIcon(new ImageIcon(StudentPage.class.getResource("/images/icons/cash.png")));
		lblNewLabel_2_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_1_1_1.setBounds(10, 11, 78, 78);
		panel_9_6_1_1.add(lblNewLabel_2_1_1_1);
		
		JLabel lblNewLabel_4_4_1_1 = new JLabel("Cash");
		lblNewLabel_4_4_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_4_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 13));
		lblNewLabel_4_4_1_1.setBounds(105, 25, 110, 50);
		panel_9_6_1_1.add(lblNewLabel_4_4_1_1);
		
		JLabel lblNewLabel_4_1_2_3 = new JLabel("Select mode of payment:");
		lblNewLabel_4_1_2_3.setHorizontalAlignment(SwingConstants.LEFT);
		lblNewLabel_4_1_2_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3.setBounds(43, 159, 225, 30);
		panel_10_1.add(lblNewLabel_4_1_2_3);
		
		panel_credit = new RoundedPanel(20);
		panel_credit.setLayout(null);
		panel_credit.setBackground(new Color(161, 137, 131, 150));
		layeredPane_1.add(panel_credit, "name_1230316083718000");
		
		RoundedButton btnBack_3_1_1_1 = new RoundedButton("Next");
		btnBack_3_1_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3_1_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3_1_1_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3_1_1_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3_1_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPaymentPanel(panel_10_1);
			}
		});
		btnBack_3_1_1_1.setText("Cancel");
		btnBack_3_1_1_1.setForeground(Color.WHITE);
		btnBack_3_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3_1_1_1.setBackground(new Color(91, 44, 0));
		btnBack_3_1_1_1.setBounds(22, 458, 105, 31);
		panel_credit.add(btnBack_3_1_1_1);
		
		JSeparator separator_3_3_1_1_1_1_1 = new JSeparator();
		separator_3_3_1_1_1_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1_1_1_1.setBounds(12, 437, 828, 10);
		panel_credit.add(separator_3_3_1_1_1_1_1);
		
		JLabel dashmetrics_lbl_4_1_1_1_1 = new JLabel("CREDIT/DEBIT CARD");
		dashmetrics_lbl_4_1_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1_1_1_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1_1_1_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1.setBounds(5, 11, 835, 30);
		panel_credit.add(dashmetrics_lbl_4_1_1_1_1);
		
		JSeparator separator_3_3_2_1_1_1 = new JSeparator();
		separator_3_3_2_1_1_1.setForeground(new Color(91, 44, 0));
		separator_3_3_2_1_1_1.setBounds(12, 52, 825, 10);
		panel_credit.add(separator_3_3_2_1_1_1);
		
		RoundedButton btnSubmit_1_1 = new RoundedButton("Next");
		btnSubmit_1_1.setText("Submit");
		btnSubmit_1_1.setForeground(Color.WHITE);
		btnSubmit_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit_1_1.setBackground(new Color(91, 44, 0));
		btnSubmit_1_1.setBounds(855, 458, 105, 31);
		panel_credit.add(btnSubmit_1_1);
		
		JLabel lblNewLabel_4_1_2_3_1 = new JLabel("Card Number");
		lblNewLabel_4_1_2_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1.setBounds(60, 125, 140, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1);
		
		textField_8 = new JTextField();
		textField_8.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_8.setBounds(60, 155, 330, 30);
		panel_credit.add(textField_8);
		textField_8.setColumns(10);
		
		JLabel lblNewLabel_4_1_2_3_1_1 = new JLabel("Name on Card");
		lblNewLabel_4_1_2_3_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_1.setBounds(60, 221, 140, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1_1);
		
		textField_9 = new JTextField();
		textField_9.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_9.setColumns(10);
		textField_9.setBounds(60, 252, 330, 30);
		panel_credit.add(textField_9);
		
		JLabel lblNewLabel_4_1_2_3_1_1_1 = new JLabel("Expiry Date");
		lblNewLabel_4_1_2_3_1_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_1_1.setBounds(60, 319, 140, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1_1_1);
		
		textField_10 = new JTextField();
		textField_10.setFont(new Font("Tahoma", Font.PLAIN, 15));
		textField_10.setColumns(10);
		textField_10.setBounds(60, 350, 160, 30);
		panel_credit.add(textField_10);
		
		JLabel lblNewLabel_4_1_2_3_1_1_1_1 = new JLabel("Security Code");
		lblNewLabel_4_1_2_3_1_1_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_1_1_1.setBounds(230, 319, 140, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1_1_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4 = new JLabel("#### #### #### ####");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4.setBounds(60, 190, 330, 20);
		panel_credit.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_1 = new JLabel("Name");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1.setBounds(60, 288, 330, 20);
		panel_credit.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1 = new JLabel("MM/dd");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1.setBounds(60, 387, 160, 20);
		panel_credit.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1 = new JLabel("***");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1.setBounds(230, 387, 160, 20);
		panel_credit.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_1_1);
		
		JLabel lblNewLabel_4_1_2_3_1_3_2_1 = new JLabel("Amount to Pay (Php):");
		lblNewLabel_4_1_2_3_1_3_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3_2_1.setBounds(60, 73, 179, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1_3_2_1);
		
		lblAmountCreditDebit = new JLabel("");
		lblAmountCreditDebit.setForeground(Color.WHITE);
		lblAmountCreditDebit.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblAmountCreditDebit.setBounds(249, 73, 179, 30);
		panel_credit.add(lblAmountCreditDebit);
		
		JLabel lblNewLabel_4_1_2_3_1_2_1 = new JLabel("Enter amount: ");
		lblNewLabel_4_1_2_3_1_2_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 20));
		lblNewLabel_4_1_2_3_1_2_1.setBounds(500, 190, 140, 30);
		panel_credit.add(lblNewLabel_4_1_2_3_1_2_1);
		
		tfCreditAmount = new JTextField();
		tfCreditAmount.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tfCreditAmount.setColumns(10);
		tfCreditAmount.setBounds(500, 231, 280, 31);
		panel_credit.add(tfCreditAmount);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1 = new JLabel("Full or partial payment");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1.setBounds(500, 271, 280, 20);
		panel_credit.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_3_1);
		
		RoundedButton btnPay_1 = new RoundedButton("Next");
		btnPay_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPay_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPay_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPay_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnPay_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				pay("Credit/debit card", tfCreditAmount, textField_8, textField_9, textField_10, passwordField);
			}
		});
		btnPay_1.setText("Pay");
		btnPay_1.setForeground(Color.WHITE);
		btnPay_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		btnPay_1.setBackground(new Color(91, 44, 0));
		btnPay_1.setBounds(587, 302, 105, 31);
		panel_credit.add(btnPay_1);
		
		panel_ewallet = new RoundedPanel(20);
		panel_ewallet.setLayout(null);
		panel_ewallet.setBackground(new Color(161, 137, 131, 150));
		layeredPane_1.add(panel_ewallet, "name_1236358646436700");
		
		RoundedButton btnBack_3_1_1_1_2 = new RoundedButton("Next");
		btnBack_3_1_1_1_2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPaymentPanel(panel_10_1);
			}
		});
		btnBack_3_1_1_1_2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3_1_1_1_2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3_1_1_1_2.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3_1_1_1_2.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3_1_1_1_2.setText("Cancel");
		btnBack_3_1_1_1_2.setForeground(Color.WHITE);
		btnBack_3_1_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3_1_1_1_2.setBackground(new Color(91, 44, 0));
		btnBack_3_1_1_1_2.setBounds(22, 458, 105, 31);
		panel_ewallet.add(btnBack_3_1_1_1_2);
		
		JSeparator separator_3_3_1_1_1_1_1_2 = new JSeparator();
		separator_3_3_1_1_1_1_1_2.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1_1_1_1_2.setBounds(12, 437, 828, 10);
		panel_ewallet.add(separator_3_3_1_1_1_1_1_2);
		
		JLabel dashmetrics_lbl_4_1_1_1_1_2 = new JLabel("E-WALLET");
		dashmetrics_lbl_4_1_1_1_1_2.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1_1_1_1_2.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1_2.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1_1_1_1_2.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1_2.setBounds(5, 11, 835, 30);
		panel_ewallet.add(dashmetrics_lbl_4_1_1_1_1_2);
		
		JSeparator separator_3_3_2_1_1_1_2 = new JSeparator();
		separator_3_3_2_1_1_1_2.setForeground(new Color(91, 44, 0));
		separator_3_3_2_1_1_1_2.setBounds(12, 52, 825, 10);
		panel_ewallet.add(separator_3_3_2_1_1_1_2);
		
		RoundedButton btnSubmit_1_1_2 = new RoundedButton("Next");
		btnSubmit_1_1_2.setText("Submit");
		btnSubmit_1_1_2.setForeground(Color.WHITE);
		btnSubmit_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit_1_1_2.setBackground(new Color(91, 44, 0));
		btnSubmit_1_1_2.setBounds(855, 458, 105, 31);
		panel_ewallet.add(btnSubmit_1_1_2);
		
		JLabel lblNewLabel_4_1_2_3_1_3 = new JLabel("Account Number");
		lblNewLabel_4_1_2_3_1_3.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3.setBounds(259, 146, 200, 30);
		panel_ewallet.add(lblNewLabel_4_1_2_3_1_3);
		
		textField_13 = new JTextField();
		textField_13.setColumns(10);
		textField_13.setBounds(259, 176, 330, 30);
		panel_ewallet.add(textField_13);
		
		JLabel lblNewLabel_4_1_2_3_1_1_2 = new JLabel("Amount");
		lblNewLabel_4_1_2_3_1_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_1_2.setBounds(259, 242, 140, 30);
		panel_ewallet.add(lblNewLabel_4_1_2_3_1_1_2);
		
		tfEwalletAmount = new JTextField();
		tfEwalletAmount.setColumns(10);
		tfEwalletAmount.setBounds(259, 273, 330, 30);
		panel_ewallet.add(tfEwalletAmount);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_2 = new JLabel("#### #### #### ####");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_2.setBounds(259, 211, 330, 20);
		panel_ewallet.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_2);
		
		JLabel lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2 = new JLabel("Full or partial payment");
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2.setBounds(259, 314, 330, 20);
		panel_ewallet.add(lblNewLabel_4_1_1_1_1_1_1_1_2_4_1_2);
		
		RoundedButton btnEnter_1 = new RoundedButton("Next");
		btnEnter_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnEnter_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnEnter_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnEnter_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnEnter_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				pay("E-wallet", tfEwalletAmount, textField_13);
			}
		});
		btnEnter_1.setText("Enter");
		btnEnter_1.setForeground(Color.WHITE);
		btnEnter_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnEnter_1.setBackground(new Color(91, 44, 0));
		btnEnter_1.setBounds(372, 370, 105, 31);
		panel_ewallet.add(btnEnter_1);
		
		JLabel lblNewLabel_4_1_2_3_1_3_2 = new JLabel("Amount to Pay (Php):");
		lblNewLabel_4_1_2_3_1_3_2.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3_2.setBounds(35, 73, 179, 30);
		panel_ewallet.add(lblNewLabel_4_1_2_3_1_3_2);
		
		lblAmountEwallet = new JLabel("");
		lblAmountEwallet.setForeground(Color.WHITE);
		lblAmountEwallet.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblAmountEwallet.setBounds(224, 73, 179, 30);
		panel_ewallet.add(lblAmountEwallet);
		
		panel_cash = new RoundedPanel(20);
		panel_cash.setLayout(null);
		panel_cash.setBackground(new Color(161, 137, 131, 150));
		layeredPane_1.add(panel_cash, "name_122747827176600");
		
		RoundedButton btnBack_3_1_1_1_2_1 = new RoundedButton("Next");
		btnBack_3_1_1_1_2_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				switchPaymentPanel(panel_10_1);
			}
		});
		btnBack_3_1_1_1_2_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnBack_3_1_1_1_2_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnBack_3_1_1_1_2_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnBack_3_1_1_1_2_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnBack_3_1_1_1_2_1.setText("Back");
		btnBack_3_1_1_1_2_1.setForeground(Color.WHITE);
		btnBack_3_1_1_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnBack_3_1_1_1_2_1.setBackground(new Color(91, 44, 0));
		btnBack_3_1_1_1_2_1.setBounds(22, 458, 105, 31);
		panel_cash.add(btnBack_3_1_1_1_2_1);
		
		JSeparator separator_3_3_1_1_1_1_1_2_1 = new JSeparator();
		separator_3_3_1_1_1_1_1_2_1.setForeground(new Color(91, 44, 0));
		separator_3_3_1_1_1_1_1_2_1.setBounds(12, 437, 828, 10);
		panel_cash.add(separator_3_3_1_1_1_1_1_2_1);
		
		JLabel dashmetrics_lbl_4_1_1_1_1_2_1 = new JLabel("CASH PAYMENT");
		dashmetrics_lbl_4_1_1_1_1_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		dashmetrics_lbl_4_1_1_1_1_2_1.setForeground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1_2_1.setFont(new Font("Bookman Old Style", Font.BOLD, 20));
		dashmetrics_lbl_4_1_1_1_1_2_1.setBackground(Color.WHITE);
		dashmetrics_lbl_4_1_1_1_1_2_1.setBounds(5, 11, 835, 30);
		panel_cash.add(dashmetrics_lbl_4_1_1_1_1_2_1);
		
		JSeparator separator_3_3_2_1_1_1_2_1 = new JSeparator();
		separator_3_3_2_1_1_1_2_1.setForeground(new Color(91, 44, 0));
		separator_3_3_2_1_1_1_2_1.setBounds(12, 52, 825, 10);
		panel_cash.add(separator_3_3_2_1_1_1_2_1);
		
		RoundedButton btnSubmit_1_1_2_1 = new RoundedButton("Next");
		btnSubmit_1_1_2_1.setText("Submit");
		btnSubmit_1_1_2_1.setForeground(Color.WHITE);
		btnSubmit_1_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit_1_1_2_1.setBackground(new Color(91, 44, 0));
		btnSubmit_1_1_2_1.setBounds(855, 458, 105, 31);
		panel_cash.add(btnSubmit_1_1_2_1);
		
		JLabel lblNewLabel_4_1_2_3_1_3_1 = new JLabel("You may proceed to the Cashier's Office for processing of Cash Payments.");
		lblNewLabel_4_1_2_3_1_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_2_3_1_3_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3_1.setBounds(112, 205, 625, 31);
		panel_cash.add(lblNewLabel_4_1_2_3_1_3_1);
		
		JLabel lblNewLabel_4_1_2_3_1_3_1_1 = new JLabel("You may find the Cashier's Office at the Lobby Area (GroundFloor) on");
		lblNewLabel_4_1_2_3_1_3_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_2_3_1_3_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3_1_1.setBounds(112, 234, 625, 31);
		panel_cash.add(lblNewLabel_4_1_2_3_1_3_1_1);
		
		JLabel lblNewLabel_4_1_2_3_1_3_1_1_1 = new JLabel("Window 6 of Frances University - Institute of Technology");
		lblNewLabel_4_1_2_3_1_3_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_2_3_1_3_1_1_1.setForeground(Color.WHITE);
		lblNewLabel_4_1_2_3_1_3_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_4_1_2_3_1_3_1_1_1.setBounds(112, 265, 625, 31);
		panel_cash.add(lblNewLabel_4_1_2_3_1_3_1_1_1);
		
		JLabel lblNewLabel_2_4 = new JLabel("");
		lblNewLabel_2_4.setVerticalAlignment(SwingConstants.BOTTOM);
		lblNewLabel_2_4.setIcon(new ImageIcon(StudentPage.class.getResource("/images/campus-bg.jpg")));
		lblNewLabel_2_4.setBounds(0, 70, 1184, 66);
		contentPane.add(lblNewLabel_2_4);
		
		passwordField = new JPasswordField();
		passwordField.setBounds(230, 350, 160, 30);
		panel_credit.add(passwordField);

		loadCourses();
		loadBalance();
	}
}
