package sers.ui;

import sers.data.Database;
import sers.service.Fees;
import sers.service.Mailer;
import sers.service.Passwords;
import sers.ui.parts.ApplicantSummary;
import sers.ui.parts.RoundedButton;
import sers.ui.parts.RoundedPanel;
import sers.ui.parts.Tables;
import sers.util.Checks;
import sers.util.Names;

import java.awt.EventQueue;
import javax.swing.JTextArea;
import java.util.Map;
import java.util.LinkedHashMap;

import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import java.awt.Color;
import java.awt.Cursor;

import javax.swing.JLayeredPane;
import javax.swing.JOptionPane;

import java.awt.CardLayout;
import javax.swing.JButton;
import java.awt.Font;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.JLabel;
import javax.swing.JSeparator;
import javax.swing.JTextField;
import javax.swing.SwingConstants;
import javax.swing.JComboBox;
import javax.swing.JTextPane;
import javax.swing.DefaultComboBoxModel;
import javax.swing.JScrollPane;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.regex.*;
import javax.swing.ImageIcon;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.JTable;
import javax.swing.JRadioButton;
import javax.swing.table.DefaultTableModel;

import jakarta.mail.MessagingException;
import javax.swing.ButtonGroup;
import javax.swing.border.EtchedBorder;
import javax.swing.ScrollPaneConstants;
import javax.swing.border.LineBorder;


public class RegistrationPage extends JFrame {

	private static final long serialVersionUID = 1L;
	private JPanel contentPane;
	private JTextField tfPhone;
	private JTextField tfEmail;
	private JTextField tfCAbrgy;
	private JTextField tfPAbrgy;
	private JTextField tfNationality;
	private JTextField tfDOB;
	private JTextField tfAge;
	private JTextField tfFirstName;
	private JTextField tfMiddleName;
	private JTextField tfLastName;
	private JTextField tfSchoolTp;
	private JTextField tfSchoolEmail;
	private JTextField tfSchoolAddress;
	private JTextField tfSchoolName;
	private JTextField tfStrandCourse;
	private JTextField tfparentPhone;
	private JTextField tfGuardian;
	private JTextField tfRelationship;
	private JTextField tfMother;
	private JTextField tfFather;
	private JTable tableFees;
	private JTextField tfInPayment;
	private JTable tableTotalFees;
	private final ButtonGroup buttonGroup = new ButtonGroup();
	
	String firstname, midname, lastname, dob, age, gender, nationality, permadd, curradd, email, phone, program, yearlvl; 
	String father, mother, parentphone, guardian, relationship;
	String prevschool, strandcourse, schooladd, schoolemail, telephone, type, block, semester;
	JLayeredPane layeredPane;
	JPanel panel_sr1, panel_sr2, panel_sr3, panel_sr4;
	JTextPane textPaneReview; 
	JComboBox<Object> comboBoxGender, comboBoxProgram, comboBoxYearlvl, comboBoxType, comboBoxSemester, comboBoxBlock;
	JLabel lblbtnBack, lblAmount, lblMin, lblAOFProgram, lblAOFSemester, lblAOFYearlvl;
	JRadioButton rdbtnYes, rdbtnNo;
	JButton btnPay, btnPrevious_1_1, btnSubmit_1;
	int initialPayment;
	int totalFees;

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					RegistrationPage frame = new RegistrationPage();
					frame.setVisible(true);
					frame.setLocationRelativeTo(null);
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
	
	private void updateBlockOptions() {

		comboBoxBlock.setModel(new DefaultComboBoxModel<>(new String[]{""}));
	    
	    if (comboBoxType.getSelectedIndex() == 1) { 
	       
	        String program = comboBoxProgram.getSelectedItem().toString();
	        String yearLevel = comboBoxYearlvl.getSelectedItem().toString();
	        
	        // Initialize filtered block options
	        List<String> filteredBlocks = new ArrayList<>();
	        
	        if (program.equals("Bachelor of Science in Information Technology")) {
	            
	            if (yearLevel.contains("1st Year")) {
	                filteredBlocks.add("BSIT 1104");
	                filteredBlocks.add("BSIT 1105");
	            } else if (yearLevel.contains("2nd Year")) {
	                filteredBlocks.add("BSIT 2104");
	                filteredBlocks.add("BSIT 2105");
	            } else if (yearLevel.contains("3rd Year")) {
	                filteredBlocks.add("BSIT 3104");
	                filteredBlocks.add("BSIT 3105");
	            } else if (yearLevel.contains("4th Year")) {
	                filteredBlocks.add("BSIT 4104");
	                filteredBlocks.add("BSIT 4105");
	            }
	        } else if (program.equals("Bachelor of Science in Computer Science")) {
	            
	            if (yearLevel.contains("1st Year")) {
	                filteredBlocks.add("BSCS 1104");
	                filteredBlocks.add("BSCS 1105");
	            } else if (yearLevel.contains("2nd Year")) {
	                filteredBlocks.add("BSCS 2104");
	                filteredBlocks.add("BSCS 2105");
	            } else if (yearLevel.contains("3rd Year")) {
	                filteredBlocks.add("BSCS 3104");
	                filteredBlocks.add("BSCS 3105");
	            } else if (yearLevel.contains("4th Year")) {
	                filteredBlocks.add("BSCS 4104");
	                filteredBlocks.add("BSCS 4105");
	            }
	        } else if (program.equals("Bachelor of Science in Computer Engineering")) {
	            
	            if (yearLevel.contains("1st Year")) {
	                filteredBlocks.add("BSCpE 1104");
	                filteredBlocks.add("BSCpE 1105");
	            } else if (yearLevel.contains("2nd Year")) {
	                filteredBlocks.add("BSCpE 2104");
	                filteredBlocks.add("BSCpE 2105");
	            } else if (yearLevel.contains("3rd Year")) {
	                filteredBlocks.add("BSCpE 3104");
	                filteredBlocks.add("BSCpE 3105");
	            } else if (yearLevel.contains("4th Year")) {
	                filteredBlocks.add("BSCpE 4104");
	                filteredBlocks.add("BSCpE 4105");
	            }
	        }

	        // Update comboBoxBlock model with the filtered blocks
	        comboBoxBlock.setModel(new DefaultComboBoxModel<>(filteredBlocks.toArray(new String[0])));
	    } else {  
	        
	        comboBoxBlock.setModel(new DefaultComboBoxModel<>(new String[]{"N/A"}));
	    }
	}
	
	private void say(String message) {
		JOptionPane.showMessageDialog(this, message);
	}

	private void complain(String message) {
		JOptionPane.showMessageDialog(this, message, "Error", JOptionPane.ERROR_MESSAGE);
	}

	private void calculateAge() {
		int age = Checks.age(tfDOB.getText());
		tfAge.setText(age < 0 ? "" : String.valueOf(age));
	}

	/** Page 1: personal information. */
	private void finishPersonalInfo() {
		firstname = tfFirstName.getText().trim();
		midname = tfMiddleName.getText().trim();
		lastname = tfLastName.getText().trim();
		dob = tfDOB.getText().trim();
		gender = (String) comboBoxGender.getSelectedItem();
		nationality = tfNationality.getText().trim();
		permadd = tfPAbrgy.getText().trim();
		curradd = tfCAbrgy.getText().trim();
		email = tfEmail.getText().trim();
		phone = tfPhone.getText().trim();

		if (Checks.anyBlank(firstname, lastname, dob, gender, nationality, permadd, curradd, email, phone)) {
			complain("Please input all text fields. Only the middle name may be empty.");
			return;
		}
		if (Checks.age(dob) < 0) {
			complain("Date of Birth must be a real date in MM/dd/yyyy format.");
			tfDOB.requestFocus();
			return;
		}
		if (!Checks.isEmail(email)) {
			complain("Invalid email address");
			tfEmail.requestFocus();
			return;
		}
		age = String.valueOf(Checks.age(dob));
		switchPanel(panel_sr2);
	}

	/** Page 2: guardian, previous school and program. */
	private void finishSchoolInfo() {
		father = tfFather.getText().trim();
		mother = tfMother.getText().trim();
		guardian = tfGuardian.getText().trim();
		relationship = tfRelationship.getText().trim();
		parentphone = tfparentPhone.getText().trim();
		prevschool = tfSchoolName.getText().trim();
		strandcourse = tfStrandCourse.getText().trim();
		schooladd = tfSchoolAddress.getText().trim();
		schoolemail = tfSchoolEmail.getText().trim();
		telephone = tfSchoolTp.getText().trim();
		program = (String) comboBoxProgram.getSelectedItem();
		yearlvl = (String) comboBoxYearlvl.getSelectedItem();
		type = (String) comboBoxType.getSelectedItem();
		semester = (String) comboBoxSemester.getSelectedItem();
		block = (String) comboBoxBlock.getSelectedItem();

		if (father.isEmpty() && mother.isEmpty() && guardian.isEmpty()) {
			complain("Please give the name of a parent or guardian.");
			return;
		}
		if (!guardian.isEmpty() && relationship.isEmpty()) {
			complain("Please give the guardian's relationship to the student.");
			return;
		}
		if (parentphone.isEmpty()) {
			complain("Guardian/Parent's Contact Information is required.");
			return;
		}
		if (Checks.anyBlank(prevschool, strandcourse, schooladd, schoolemail, telephone, program, yearlvl, type, semester, block)) {
			complain("Please input all text fields.");
			return;
		}
		if (!Checks.isEmail(schoolemail)) {
			complain("Invalid email address");
			tfSchoolEmail.requestFocus();
			return;
		}
		father = orNotGiven(father);
		mother = orNotGiven(mother);
		guardian = orNotGiven(guardian);
		relationship = orNotGiven(relationship);

		textPaneReview.setText(ApplicantSummary.toHtml(details(), 18));
		textPaneReview.setCaretPosition(0);
		switchPanel(panel_sr3);
		say("\n  Please review all the details you have entered before proceeding.  \n\n");
	}

	private static String orNotGiven(String text) {
		return text.isEmpty() ? "N/A" : text;
	}

	/** Everything the applicant typed, under the matching column names of the Applicants table. */
	private Map<String, String> details() {
		Map<String, String> details = new LinkedHashMap<>();
		details.put("fname", firstname);
		details.put("mname", midname);
		details.put("lname", lastname);
		details.put("dob", dob);
		details.put("age", age);
		details.put("gender", gender);
		details.put("nationality", nationality);
		details.put("permadd", permadd);
		details.put("curradd", curradd);
		details.put("email", email);
		details.put("phone", phone);
		details.put("father", father);
		details.put("mother", mother);
		details.put("guardian", guardian);
		details.put("relationship", relationship);
		details.put("parphone", parentphone);
		details.put("prevschool", prevschool);
		details.put("strand_prog", strandcourse);
		details.put("schadd", schooladd);
		details.put("schemail", schoolemail);
		details.put("schphone", telephone);
		details.put("type", type);
		details.put("yearlvl", yearlvl);
		details.put("program", program);
		details.put("block", block);
		details.put("semester", semester);
		return details;
	}

	/** Shows this semester's courses and the total. Irregular students get their courses from the admin later. */
	private void loadFees() throws SQLException {
		((DefaultTableModel) tableFees.getModel()).setRowCount(0);
		totalFees = Fees.MISCELLANEOUS;
		if (type.equals("Regular")) {
			Tables.fill(tableFees, "SELECT courseCode, courseName, units, fees FROM Courses "
					+ "WHERE program = ? AND yearlvl = ? AND semester = ? ORDER BY courseID",
					List.of(program, Names.shortYear(yearlvl), semester), "courseCode", "courseName", "units", "fees");
			for (int row = 0; row < tableFees.getRowCount(); row++) {
				totalFees += Integer.parseInt(tableFees.getValueAt(row, 3).toString());
			}
		}
		DefaultTableModel total = (DefaultTableModel) tableTotalFees.getModel();
		total.setRowCount(0);
		total.addRow(new Object[] { totalFees });
		tableTotalFees.setRowHeight(43);
	}

	private void confirmInitialPayment() {
		int amount = Checks.amount(tfInPayment.getText());
		if (amount < Fees.MIN_INITIAL_PAYMENT) {
			say("\n  The minimum initial payment is Php 1,000.  \n\n");
			return;
		}
		if (type.equals("Regular") && amount > totalFees) {
			say("\n  Your total fees are only Php " + totalFees + ".  \n\n");
			return;
		}
		if (JOptionPane.showConfirmDialog(this, "\n    Confirm Payment? \n\n", "", JOptionPane.YES_NO_OPTION) == JOptionPane.YES_OPTION) {
			tfInPayment.setEditable(false);
			btnPay.setEnabled(false);
			rdbtnYes.setEnabled(false);
			rdbtnNo.setEnabled(false);
			btnSubmit_1.setEnabled(true);
		}
	}

	/** Saves the application, assigns a regular student's courses and gives the student their login. */
	private void submit() {
		int payment = Checks.amount(tfInPayment.getText());
		if (payment < 0) {
			say("Please check the payment amount.");
			return;
		}
		btnSubmit_1.setEnabled(false); // no second application from a double click
		String password = Passwords.randomPassword();
		String studentID;
		try {
			studentID = save(payment, Passwords.hash(password.toCharArray()));
		} catch (SQLException e) {
			btnSubmit_1.setEnabled(true);
			Database.showError(this, e);
			return;
		}

		String login = "STUDENT ID: " + studentID + "\nPASSWORD: " + password;
		boolean emailed = false;
		if (Mailer.isConfigured()) {
			setCursor(Cursor.getPredefinedCursor(Cursor.WAIT_CURSOR));
			try {
				Mailer.send(email, "STUDENT CREDENTIALS", "Greetings " + Names.firstLast(firstname, midname, lastname)
						+ "!\n\nYou may now use these credentials to login your account:\n" + login
						+ "\n\n\nWishing you a bright future,\nFrances University");
				emailed = true;
			} catch (MessagingException e) {
				System.err.println("Email not sent: " + e.getMessage());
			}
			setCursor(Cursor.getDefaultCursor());
		}
		if (emailed) {
			say("\n  Your application was submitted. \n\n  Please refer to the email we sent you for your credentials.  \n  Thank You!  \n\n");
		} else {
			// The password is not stored anywhere readable, so this is the only chance to note it down.
			JTextArea text = new JTextArea("Your application was submitted.\nPlease write down your login now, it is only shown once:\n\n" + login);
			text.setEditable(false);
			JOptionPane.showMessageDialog(this, text, "Submitted", JOptionPane.INFORMATION_MESSAGE);
		}
		dispose();
		LoginPage.main(null);
	}

	/** Saves the applicant and their courses together, and returns the new student ID. */
	private String save(int payment, String passwordHash) throws SQLException {
		Map<String, String> details = details();
		List<Object> params = new ArrayList<>(details.values());
		params.add(payment);
		params.add(passwordHash);
		String sql = "INSERT INTO Applicants (" + String.join(", ", details.keySet())
				+ ", inpayment, studPass, finalpayment, regStatus) VALUES ("
				+ "?, ".repeat(params.size()) + "0, 'Pending') RETURNING applicantID, studID";

		return Database.inTransaction(con -> {
			int[] applicantID = new int[1];
			String studentID = Database.query(con, sql, rs -> {
				rs.next();
				applicantID[0] = rs.getInt("applicantID");
				return rs.getString("studID");
			}, params.toArray());
			if (type.equals("Regular")) {
				Database.update(con, "INSERT INTO Applicant_Courses (applicantID, courseID) SELECT ?, courseID FROM Courses "
						+ "WHERE program = ? AND yearlvl = ? AND semester = ?",
						applicantID[0], program, Names.shortYear(yearlvl), semester);
			}
			return studentID;
		});
	}

	//MAIN FRAME
	public RegistrationPage() {
		
		setUndecorated(true);
		setTitle("Student Registration and Enrollment System");
		setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		setBounds(565, 120, 1000, 760);
		contentPane = new JPanel();
		contentPane.setBackground(new Color(255, 237, 223));
		contentPane.setBorder(new EmptyBorder(0, 0, 0, 0));

		setContentPane(contentPane);
		contentPane.setLayout(null);
		
		layeredPane = new JLayeredPane();
		layeredPane.setBounds(10, 81, 980, 649);
		contentPane.add(layeredPane);
		layeredPane.setLayout(new CardLayout(0, 0));
		
		panel_sr1 = new JPanel();
		panel_sr1.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_sr1, "name_169931557286600");
		panel_sr1.setLayout(null);
		
	
		//NEXT1
		JButton btnNext = new RoundedButton("Next");
		btnNext.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnNext.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnNext.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnNext.setBackground(new Color(102, 40, 0));
			}
		});
		btnNext.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				finishPersonalInfo();
			}
		});
		btnNext.setBackground(new Color(91, 44, 0));
		btnNext.setForeground(new Color(255, 255, 255));
		btnNext.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnNext.setBounds(810, 610, 105, 31);
		panel_sr1.add(btnNext);
		
		JLabel lblNewLabel = new JLabel("STUDENT REGISTRATION FORM");
		lblNewLabel.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel.setFont(new Font("Book Antiqua", Font.BOLD, 22));
		lblNewLabel.setBounds(207, 5, 566, 31);
		panel_sr1.add(lblNewLabel);
		
		JSeparator separator = new JSeparator();
		separator.setForeground(new Color(91, 44, 0));
		separator.setBounds(10, 40, 960, 10);
		panel_sr1.add(separator);
		
		JSeparator separator_2 = new JSeparator();
		separator_2.setForeground(new Color(91, 44, 0));
		separator_2.setBounds(10, 597, 960, 10);
		panel_sr1.add(separator_2);
		
		JPanel panel_3 = new RoundedPanel(20);
		panel_3.setBackground(new Color(161, 137, 131, 150));
		panel_3.setBounds(65, 52, 850, 534);
		panel_sr1.add(panel_3);
		panel_3.setLayout(null);
		
		JLabel lblNewLabel_4_3_2_1_1 = new JLabel("Phone Number");
		lblNewLabel_4_3_2_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_3_2_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_3_2_1_1.setBounds(294, 489, 210, 14);
		panel_3.add(lblNewLabel_4_3_2_1_1);
		
		tfPhone = new JTextField();
		tfPhone.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
				char c = e.getKeyChar();
		        
		        if (!Character.isDigit(c)||tfPhone.getText().length() >= 11) {
		            e.consume(); 
		        }
			}
		});
		tfPhone.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfPhone.setColumns(10);
		tfPhone.setBounds(294, 460, 210, 25);
		panel_3.add(tfPhone);
		
		JLabel lblNewLabel_4_3_2_1 = new JLabel("Email");
		lblNewLabel_4_3_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_3_2_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_3_2_1.setBounds(54, 489, 230, 14);
		panel_3.add(lblNewLabel_4_3_2_1);
		
		tfEmail = new JTextField();
		tfEmail.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfEmail.setColumns(10);
		tfEmail.setBounds(54, 460, 230, 25);
		panel_3.add(tfEmail);
		
		JLabel lblNewLabel_3_1_4_1_1 = new JLabel("Contact Information");
		lblNewLabel_3_1_4_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_4_1_1.setBounds(54, 439, 152, 14);
		panel_3.add(lblNewLabel_3_1_4_1_1);
		
		JLabel lblNewLabel_4_3_1 = new JLabel("Street No. ,  Barangay,  City,  State/Province,  Region");
		lblNewLabel_4_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_3_1.setBounds(54, 414, 741, 14);
		panel_3.add(lblNewLabel_4_3_1);
		
		tfCAbrgy = new JTextField();
		tfCAbrgy.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfCAbrgy.setColumns(10);
		tfCAbrgy.setBounds(54, 385, 741, 25);
		panel_3.add(tfCAbrgy);
		
		JLabel lblNewLabel_3_1_4_1 = new JLabel("Current Address");
		lblNewLabel_3_1_4_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_4_1.setBounds(54, 364, 126, 14);
		panel_3.add(lblNewLabel_3_1_4_1);
		
		JLabel lblNewLabel_4_3 = new JLabel("Street No. ,  Barangay,  City,  State/Province,  Region");
		lblNewLabel_4_3.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_3.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_3.setBounds(55, 339, 740, 14);
		panel_3.add(lblNewLabel_4_3);
		
		tfPAbrgy = new JTextField();
		tfPAbrgy.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfPAbrgy.setColumns(10);
		tfPAbrgy.setBounds(55, 310, 740, 25);
		panel_3.add(tfPAbrgy);
		
		JLabel lblNewLabel_3_1_4 = new JLabel("Permanent Address");
		lblNewLabel_3_1_4.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_4.setBounds(55, 285, 174, 14);
		panel_3.add(lblNewLabel_3_1_4);
		
		comboBoxGender = new JComboBox<Object>();
		comboBoxGender.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Male", "Female"}));
		comboBoxGender.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxGender.setBounds(55, 234, 130, 25);
		panel_3.add(comboBoxGender);
		
		tfNationality = new JTextField();
		tfNationality.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfNationality.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfNationality.setColumns(10);
		tfNationality.setBounds(195, 234, 200, 25);
		panel_3.add(tfNationality);
		
		JLabel lblNewLabel_3_1_3 = new JLabel("Nationality");
		lblNewLabel_3_1_3.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_3.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_3.setBounds(195, 212, 126, 25);
		panel_3.add(lblNewLabel_3_1_3);
		
		JLabel lblNewLabel_3_1_2 = new JLabel("Gender");
		lblNewLabel_3_1_2.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_2.setBounds(55, 212, 126, 25);
		panel_3.add(lblNewLabel_3_1_2);
		
		JLabel lblNewLabel_4_2 = new JLabel("MM/dd/yyyy");
		lblNewLabel_4_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_2.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_2.setBounds(55, 187, 240, 14);
		panel_3.add(lblNewLabel_4_2);
		
		tfDOB = new JTextField();
		tfDOB.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
				char c = e.getKeyChar();

                if (!Character.isDigit(c) && c != '/') {
                    e.consume();  
                }
                if (tfDOB.getText().length() >= 10) {
                	e.consume();
                }
			}
		});
        tfDOB.getDocument().addDocumentListener(new DocumentListener() {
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
		tfDOB.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfDOB.setColumns(10);
		tfDOB.setBounds(55, 158, 240, 25);
		panel_3.add(tfDOB);
		
		tfAge = new JTextField();
		tfAge.setEditable(false);
		tfAge.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfAge.setColumns(10);
		tfAge.setBounds(305, 158, 90, 25);
		panel_3.add(tfAge);
		
		JLabel lblNewLabel_3_1_1 = new JLabel("Age");
		lblNewLabel_3_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1_1.setBounds(305, 134, 73, 25);
		panel_3.add(lblNewLabel_3_1_1);
		
		JLabel lblNewLabel_3_1 = new JLabel("Date of Birth");
		lblNewLabel_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_1.setBounds(55, 137, 126, 14);
		panel_3.add(lblNewLabel_3_1);
		
		JLabel lblNewLabel_4 = new JLabel("First Name");
		lblNewLabel_4.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4.setBounds(55, 115, 240, 14);
		panel_3.add(lblNewLabel_4);
		
		tfFirstName = new JTextField();
		tfFirstName.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfFirstName.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfFirstName.setColumns(10);
		tfFirstName.setBounds(55, 86, 240, 25);
		panel_3.add(tfFirstName);
		
		JLabel lblNewLabel_3 = new JLabel("Full Name");
		lblNewLabel_3.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3.setBounds(55, 65, 126, 14);
		panel_3.add(lblNewLabel_3);
		
		tfMiddleName = new JTextField();
		tfMiddleName.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfMiddleName.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfMiddleName.setColumns(10);
		tfMiddleName.setBounds(305, 86, 240, 25);
		panel_3.add(tfMiddleName);
		
		JLabel lblNewLabel_4_1 = new JLabel("Middle Name");
		lblNewLabel_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_1.setBounds(305, 115, 240, 14);
		panel_3.add(lblNewLabel_4_1);
		
		JLabel lblNewLabel_4_1_1 = new JLabel("Last Name");
		lblNewLabel_4_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_1_1.setBounds(555, 115, 240, 14);
		panel_3.add(lblNewLabel_4_1_1);
		
		tfLastName = new JTextField();
		tfLastName.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfLastName.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfLastName.setColumns(10);
		tfLastName.setBounds(555, 86, 240, 25);
		panel_3.add(tfLastName);
		
		JLabel lblNewLabel_2 = new JLabel("Personal Information");
		lblNewLabel_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2.setBounds(55, 35, 201, 14);
		panel_3.add(lblNewLabel_2);
		
		panel_sr2 = new JPanel();
		panel_sr2.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_sr2, "name_169931569794300");
		panel_sr2.setLayout(null);
		
		
		//NEXT 2
		JButton btnNext_1 = new RoundedButton("Next");
		btnNext_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnNext_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnNext_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnNext_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnNext_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				finishSchoolInfo();
			}
		});
		btnNext_1.setForeground(Color.WHITE);
		btnNext_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnNext_1.setBackground(new Color(91, 44, 0));
		btnNext_1.setBounds(810, 605, 105, 31);
		panel_sr2.add(btnNext_1);
		
		
		//PREVIOUS1
		JButton btnPrevious = new RoundedButton("Previous");
		btnPrevious.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPrevious.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPrevious.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPrevious.setBackground(new Color(102, 40, 0));
			}
		});
		btnPrevious.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				lblbtnBack.setVisible(true);
				switchPanel(panel_sr1);
			}
		});
		btnPrevious.setForeground(Color.WHITE);
		btnPrevious.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPrevious.setBackground(new Color(91, 44, 0));
		btnPrevious.setBounds(695, 605, 105, 31);
		panel_sr2.add(btnPrevious);
		
		JSeparator separator_1 = new JSeparator();
		separator_1.setForeground(new Color(91, 44, 0));
		separator_1.setBounds(10, 40, 960, 10);
		panel_sr2.add(separator_1);
		
		JPanel panel_4 = new RoundedPanel(20);
		panel_4.setBackground(new Color(161, 137, 131, 150));
		panel_4.setBounds(65, 52, 850, 534);
		panel_sr2.add(panel_4);
		panel_4.setLayout(null);
		
		tfSchoolTp = new JTextField();
		tfSchoolTp.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
				char c = e.getKeyChar();
		        
		        if (!Character.isDigit(c)||tfSchoolTp.getText().length() >= 11) {
		            e.consume(); 
		        }
			}
		});
		tfSchoolTp.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfSchoolTp.setColumns(10);
		tfSchoolTp.setBounds(391, 393, 220, 25);
		panel_4.add(tfSchoolTp);
		
		JLabel lblNewLabel_4_4_2_1_1_1 = new JLabel("Telephone");
		lblNewLabel_4_4_2_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_2_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_2_1_1_1.setBounds(391, 424, 220, 14);
		panel_4.add(lblNewLabel_4_4_2_1_1_1);
		
		JLabel lblNewLabel_4_4_2_1_1 = new JLabel("Email");
		lblNewLabel_4_4_2_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_2_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_2_1_1.setBounds(391, 342, 410, 14);
		panel_4.add(lblNewLabel_4_4_2_1_1);
		
		tfSchoolEmail = new JTextField();
		tfSchoolEmail.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfSchoolEmail.setColumns(10);
		tfSchoolEmail.setBounds(391, 311, 410, 25);
		panel_4.add(tfSchoolEmail);
		
		JLabel lblNewLabel_3_2_2_1_1 = new JLabel("School Email");
		lblNewLabel_3_2_2_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_2_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_2_1_1.setBounds(391, 290, 393, 25);
		panel_4.add(lblNewLabel_3_2_2_1_1);
		
		JLabel lblNewLabel_4_4_2_1 = new JLabel("Full Address");
		lblNewLabel_4_4_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_2_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_2_1.setBounds(391, 265, 410, 14);
		panel_4.add(lblNewLabel_4_4_2_1);
		
		tfSchoolAddress = new JTextField();
		tfSchoolAddress.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfSchoolAddress.setColumns(10);
		tfSchoolAddress.setBounds(391, 235, 410, 25);
		panel_4.add(tfSchoolAddress);
		
		JLabel lblNewLabel_4_4_2 = new JLabel("Name of School");
		lblNewLabel_4_4_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_2.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_2.setBounds(391, 112, 410, 14);
		panel_4.add(lblNewLabel_4_4_2);
		
		JLabel lblNewLabel_3_2_2_1 = new JLabel("School Address");
		lblNewLabel_3_2_2_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_2_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_2_1.setBounds(391, 214, 393, 25);
		panel_4.add(lblNewLabel_3_2_2_1);
		
		tfSchoolName = new JTextField();
		tfSchoolName.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && c != ',' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfSchoolName.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfSchoolName.setColumns(10);
		tfSchoolName.setBounds(391, 81, 410, 25);
		panel_4.add(tfSchoolName);
		
		JLabel lblPrevSchool = new JLabel("Senior High School / College Institute");
		lblPrevSchool.setVerticalAlignment(SwingConstants.TOP);
		lblPrevSchool.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblPrevSchool.setBounds(391, 60, 393, 25);
		panel_4.add(lblPrevSchool);
		
		JLabel lblNewLabel_2_2_1 = new JLabel("Previous School Information");
		lblNewLabel_2_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_2_1.setBounds(391, 35, 393, 14);
		panel_4.add(lblNewLabel_2_2_1);
		
		tfStrandCourse = new JTextField();
		tfStrandCourse.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && c != ',' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfStrandCourse.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfStrandCourse.setColumns(10);
		tfStrandCourse.setBounds(391, 158, 410, 25);
		panel_4.add(tfStrandCourse);
		
		JLabel lblTaken2 = new JLabel("Academic Strand / College Program");
		lblTaken2.setHorizontalAlignment(SwingConstants.CENTER);
		lblTaken2.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblTaken2.setBounds(391, 189, 410, 14);
		panel_4.add(lblTaken2);
		
		JLabel lblTaken = new JLabel("Academic Strand / College Program Taken");
		lblTaken.setVerticalAlignment(SwingConstants.TOP);
		lblTaken.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblTaken.setBounds(391, 137, 393, 30);
		panel_4.add(lblTaken);
		
		tfparentPhone = new JTextField();
		tfparentPhone.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
				char c = e.getKeyChar();
		        
		        if (!Character.isDigit(c)||tfparentPhone.getText().length() >= 11) {
		            e.consume(); 
		        }
			}
		});
		tfparentPhone.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfparentPhone.setColumns(10);
		tfparentPhone.setBounds(50, 393, 220, 25);
		panel_4.add(tfparentPhone);
		
		JLabel lblNewLabel_4_4_3_1 = new JLabel("Phone Number");
		lblNewLabel_4_4_3_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_3_1.setBounds(50, 424, 220, 14);
		panel_4.add(lblNewLabel_4_4_3_1);
		
		JLabel lblNewLabel_3_2_3 = new JLabel("Contact Information");
		lblNewLabel_3_2_3.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_3.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_3.setBounds(50, 372, 161, 25);
		panel_4.add(lblNewLabel_3_2_3);
		
		JLabel lblNewLabel_4_4_1_1 = new JLabel("Last Name, First Name, Middle Initial");
		lblNewLabel_4_4_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_1_1.setBounds(50, 265, 331, 14);
		panel_4.add(lblNewLabel_4_4_1_1);
		
		tfGuardian = new JTextField();
		tfGuardian.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && c != ',' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfGuardian.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfGuardian.setColumns(10);
		tfGuardian.setBounds(50, 234, 331, 25);
		panel_4.add(tfGuardian);
		
		tfRelationship = new JTextField();
		tfRelationship.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfRelationship.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfRelationship.setColumns(10);
		tfRelationship.setBounds(50, 311, 331, 25);
		panel_4.add(tfRelationship);
		
		JLabel lblNewLabel_3_2_1_1_1 = new JLabel("Relationship to Student (Optional)");
		lblNewLabel_3_2_1_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_1_1_1.setBounds(50, 290, 331, 25);
		panel_4.add(lblNewLabel_3_2_1_1_1);
		
		JLabel lblNewLabel_3_2_3_1 = new JLabel("Guardian (Optional)");
		lblNewLabel_3_2_3_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_3_1.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_3_1.setBounds(50, 214, 331, 25);
		panel_4.add(lblNewLabel_3_2_3_1);
		
		JLabel lblNewLabel_4_4_1 = new JLabel("Last Name, First Name, Middle Initial");
		lblNewLabel_4_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_1.setBounds(50, 189, 331, 14);
		panel_4.add(lblNewLabel_4_4_1);
		
		tfMother = new JTextField();
		tfMother.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && c != ',' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfMother.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfMother.setColumns(10);
		tfMother.setBounds(50, 158, 331, 25);
		panel_4.add(tfMother);
		
		JLabel lblNewLabel_3_2_3_2 = new JLabel("Mother (Maiden Name)");
		lblNewLabel_3_2_3_2.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_3_2.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_3_2.setBounds(50, 137, 331, 30);
		panel_4.add(lblNewLabel_3_2_3_2);
		
		JLabel lblNewLabel_4_4 = new JLabel("Last Name, First Name, Middle Initial");
		lblNewLabel_4_4.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4.setBounds(50, 112, 331, 14);
		panel_4.add(lblNewLabel_4_4);
		
		tfFather = new JTextField();
		tfFather.addKeyListener(new KeyAdapter() {
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isLetter(c) && c != '.' && c != ',' && !Character.isWhitespace(c)) {
			        e.consume();
			    }
			}
		});
		tfFather.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfFather.setColumns(10);
		tfFather.setBounds(50, 81, 331, 25);
		panel_4.add(tfFather);
		
		JLabel lblNewLabel_3_2_3_3 = new JLabel("Father");
		lblNewLabel_3_2_3_3.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_3_3.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_3_3.setBounds(50, 60, 331, 25);
		panel_4.add(lblNewLabel_3_2_3_3);
		
		JLabel lblNewLabel_2_2 = new JLabel("Guardian/Parent Information");
		lblNewLabel_2_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_2.setBounds(50, 35, 265, 14);
		panel_4.add(lblNewLabel_2_2);
		
		JLabel lblNewLabel_4_4_3_1_1 = new JLabel("E.g. (Uncle, Aunt, etc.)");
		lblNewLabel_4_4_3_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_4_3_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblNewLabel_4_4_3_1_1.setBounds(50, 342, 331, 14);
		panel_4.add(lblNewLabel_4_4_3_1_1);
		
		JLabel lblNewLabel_3_2_3_4 = new JLabel("Telephone");
		lblNewLabel_3_2_3_4.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_2_3_4.setFont(new Font("Book Antiqua", Font.PLAIN, 16));
		lblNewLabel_3_2_3_4.setBounds(391, 372, 161, 25);
		panel_4.add(lblNewLabel_3_2_3_4);
		
		comboBoxProgram = new JComboBox<Object>();
		comboBoxProgram.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
                if (comboBoxProgram.getSelectedIndex() != 0) {
                	
                	comboBoxYearlvl.setEnabled(true);
                	updateBlockOptions();
                } else {
                	comboBoxYearlvl.setEnabled(false);
                	comboBoxYearlvl.setSelectedIndex(0);
                }
			}
		});
		comboBoxProgram.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Bachelor of Science in Information Technology", "Bachelor of Science in Computer Science", "Bachelor of Science in Computer Engineering"}));
		comboBoxProgram.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxProgram.setBounds(50, 475, 280, 25);
		panel_4.add(comboBoxProgram);
		
		JLabel lblNewLabel_2_1_3 = new JLabel("Program Selection");
		lblNewLabel_2_1_3.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_2_1_3.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_1_3.setBounds(50, 450, 152, 25);
		panel_4.add(lblNewLabel_2_1_3);
		
		comboBoxYearlvl = new JComboBox<Object>();
		comboBoxYearlvl.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				if (comboBoxYearlvl.getSelectedIndex() != 0) {
                	
                	comboBoxSemester.setEnabled(true);
                	updateBlockOptions();
                } else {
                	comboBoxSemester.setEnabled(false);
                	comboBoxSemester.setSelectedIndex(0);
                }
			}
		});
		comboBoxYearlvl.setEnabled(false);
		comboBoxYearlvl.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Year (Freshman)", "2nd Year (Sophomore)", "3rd Year (Junior)", "4th Year (Senior)"}));
		comboBoxYearlvl.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxYearlvl.setBounds(340, 475, 140, 25);
		panel_4.add(comboBoxYearlvl);
		
		JLabel lblNewLabel_2_1_1_2 = new JLabel("Year Level");
		lblNewLabel_2_1_1_2.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_1_1_2.setBounds(340, 450, 109, 25);
		panel_4.add(lblNewLabel_2_1_1_2);
		
		comboBoxType = new JComboBox<Object>();
		comboBoxType.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				if (comboBoxType.getSelectedIndex() != 0) {
					
		            comboBoxBlock.setEnabled(true);
		            if (comboBoxType.getSelectedIndex() == 1) { 
		            	
		                updateBlockOptions();
		            } else {  
		            	
		                comboBoxBlock.setEnabled(true);
		                comboBoxBlock.setModel(new DefaultComboBoxModel<>(new String[]{"N/A"}));
		            }
		        } else {
		            comboBoxBlock.setEnabled(false);
		            comboBoxBlock.setSelectedIndex(0); 
		        }
			}
		});
		comboBoxType.setEnabled(false);
		comboBoxType.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "Regular", "Irregular"}));
		comboBoxType.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxType.setBounds(609, 475, 82, 25);
		panel_4.add(comboBoxType);
		
		JLabel lblNewLabel_2_1_1_1_1 = new JLabel("Type");
		lblNewLabel_2_1_1_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_2_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_1_1_1_1.setBounds(609, 450, 82, 25);
		panel_4.add(lblNewLabel_2_1_1_1_1);
		
		JLabel lblNewLabel_2_1_1_2_1 = new JLabel("Semester");
		lblNewLabel_2_1_1_2_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_1_1_2_1.setBounds(490, 450, 109, 25);
		panel_4.add(lblNewLabel_2_1_1_2_1);
		
		comboBoxSemester = new JComboBox<Object>();
		comboBoxSemester.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				if (comboBoxSemester.getSelectedIndex() != 0) {
                	
                	comboBoxType.setEnabled(true);
                } else {
                	comboBoxType.setEnabled(false);
                	comboBoxType.setSelectedIndex(0);
                }
			}
		});
		comboBoxSemester.setEnabled(false);
		comboBoxSemester.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "1st Semester", "2nd Semester"}));
		comboBoxSemester.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxSemester.setBounds(490, 475, 110, 25);
		panel_4.add(comboBoxSemester);
		
		comboBoxBlock = new JComboBox<Object>();
		comboBoxBlock.setEnabled(false);
		comboBoxBlock.setModel(new DefaultComboBoxModel<Object>(new String[] {"", "BSIT 1104", "BSIT 1105", "BSIT 2104", "BSIT 2105", "BSIT 3104", "BSIT 3105", "BSIT 4104", "BSIT 4105", "BSCS 1104", "BSCS 1105", "BSCS 2104", "BSCS 2105", "BSCS 3104", "BSCS 3105", "BSCS 4104", "BSCS 4105", "BSCpE 1104", "BSCpE 1105", "BSCpE 2104", "BSCpE 2105", "BSCpE 3104", "BSCpE 3105", "BSCpE 4104", "BSCpE 4105", "N/A"}));
		comboBoxBlock.setFont(new Font("Tahoma", Font.PLAIN, 13));
		comboBoxBlock.setBounds(701, 475, 100, 25);
		panel_4.add(comboBoxBlock);
		
		JLabel lblNewLabel_2_1_1_1_1_1 = new JLabel("Block");
		lblNewLabel_2_1_1_1_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_2_1_1_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblNewLabel_2_1_1_1_1_1.setBounds(701, 450, 84, 25);
		panel_4.add(lblNewLabel_2_1_1_1_1_1);
		
		JSeparator separator_1_2 = new JSeparator();
		separator_1_2.setForeground(new Color(91, 44, 0));
		separator_1_2.setBounds(10, 597, 960, 10);
		panel_sr2.add(separator_1_2);
		
		JLabel lblNewLabel_1 = new JLabel("STUDENT REGISTRATION FORM");
		lblNewLabel_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_1.setFont(new Font("Book Antiqua", Font.BOLD, 22));
		lblNewLabel_1.setBounds(207, 5, 566, 31);
		panel_sr2.add(lblNewLabel_1);
		
		panel_sr3 = new JPanel();
		panel_sr3.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_sr3, "name_169931583033900");
		panel_sr3.setLayout(null);
		
		
		//NEXT3
		JButton btnNext_2 = new RoundedButton("Next");
		btnNext_2.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnNext_2.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnNext_2.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnNext_2.setBackground(new Color(102, 40, 0));
			}
		});
		btnNext_2.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				int nextToFees = JOptionPane.showConfirmDialog(null, "\n  Your data will be submitted to the Administrator.  \n\n  Are you sure you want to proceed?  \n\n  "
																   + "If YES, you will proceed to the Assessment of Fees.      \n\n", "", JOptionPane.YES_NO_OPTION);
				if(nextToFees == JOptionPane.YES_OPTION) {
					try {
						loadFees();
					} catch (SQLException e1) {
						Database.showError(RegistrationPage.this, e1);
						return;
					}
					
					btnPrevious_1_1.setVisible(false);
					lblbtnBack.setVisible(false);
					switchPanel(panel_sr4);
					
					lblAOFProgram.setText(program);
					lblAOFYearlvl.setText(yearlvl);
					lblAOFSemester.setText(semester);
					
					if(type.equals("Regular")) {
						JOptionPane.showMessageDialog(null, "\n  Here are your fees for this semester.  \n\n");
					}else {
						JOptionPane.showMessageDialog(null, "\n  Irregular Students are yet to be enrolled  \n  in courses, but may provide initial payment.  \n\n");
					}
					
				} else {
					return;
				}
			}
		});
		btnNext_2.setForeground(Color.WHITE);
		btnNext_2.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnNext_2.setBackground(new Color(91, 44, 0));
		btnNext_2.setBounds(810, 605, 105, 31);
		panel_sr3.add(btnNext_2);
		
		
		//PREVIOUS2
		JButton btnPrevious_1 = new RoundedButton("Previous");
		btnPrevious_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPrevious_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPrevious_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPrevious_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnPrevious_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				lblbtnBack.setVisible(true);
				switchPanel(panel_sr2);
			}
		});
		btnPrevious_1.setForeground(Color.WHITE);
		btnPrevious_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPrevious_1.setBackground(new Color(91, 44, 0));
		btnPrevious_1.setBounds(695, 605, 105, 31);
		panel_sr3.add(btnPrevious_1);
		
		JSeparator separator_1_1 = new JSeparator();
		separator_1_1.setForeground(new Color(91, 44, 0));
		separator_1_1.setBounds(0, 40, 970, 10);
		panel_sr3.add(separator_1_1);
		
		JLabel lblNewLabel_1_1 = new JLabel("STUDENT REGISTRATION FORM (REVIEW)");
		lblNewLabel_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 22));
		lblNewLabel_1_1.setBounds(207, 0, 566, 31);
		panel_sr3.add(lblNewLabel_1_1);
		
		JSeparator separator_2_2 = new JSeparator();
		separator_2_2.setForeground(new Color(91, 44, 0));
		separator_2_2.setBounds(0, 597, 970, 10);
		panel_sr3.add(separator_2_2);
		
		JScrollPane scrollPane = new JScrollPane();
		scrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
		scrollPane.setViewportBorder(new LineBorder(new Color(91, 44, 0), 1, true));
		scrollPane.setBounds(65, 50, 850, 536);
		panel_sr3.add(scrollPane);
		
		textPaneReview = new JTextPane();
		textPaneReview.setContentType("text/html");
		textPaneReview.setEditable(false);
		scrollPane.setViewportView(textPaneReview);
		textPaneReview.setFont(new Font("Tahoma", Font.PLAIN, 24));
		
		panel_sr4 = new JPanel();
		panel_sr4.setLayout(null);
		panel_sr4.setBackground(new Color(255, 237, 223));
		layeredPane.add(panel_sr4, "name_186707175544600");
		
		
		//SUBMIT
		btnSubmit_1 = new RoundedButton("Submit");
		btnSubmit_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnSubmit_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnSubmit_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnSubmit_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnSubmit_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				submit();
			}
		});
		btnSubmit_1.setForeground(Color.WHITE);
		btnSubmit_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnSubmit_1.setBackground(new Color(91, 44, 0));
		btnSubmit_1.setBounds(810, 605, 105, 31);
		panel_sr4.add(btnSubmit_1);
		
		btnPrevious_1_1 = new RoundedButton("Previous");
		btnPrevious_1_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPrevious_1_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPrevious_1_1.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPrevious_1_1.setBackground(new Color(102, 40, 0));
			}
		});
		btnPrevious_1_1.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				lblbtnBack.setVisible(true);
				switchPanel(panel_sr3);
			}
		});
		btnPrevious_1_1.setForeground(Color.WHITE);
		btnPrevious_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPrevious_1_1.setBackground(new Color(91, 44, 0));
		btnPrevious_1_1.setBounds(695, 605, 105, 31);
		panel_sr4.add(btnPrevious_1_1);
		
		JSeparator separator_1_1_1 = new JSeparator();
		separator_1_1_1.setForeground(new Color(91, 44, 0));
		separator_1_1_1.setBounds(10, 40, 960, 10);
		panel_sr4.add(separator_1_1_1);
		
		JLabel lblNewLabel_1_1_1 = new JLabel("ASSESSMENT OF FEES");
		lblNewLabel_1_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_1_1_1.setFont(new Font("Book Antiqua", Font.BOLD, 22));
		lblNewLabel_1_1_1.setBounds(207, 0, 566, 31);
		panel_sr4.add(lblNewLabel_1_1_1);
		
		JSeparator separator_2_2_1 = new JSeparator();
		separator_2_2_1.setForeground(new Color(91, 44, 0));
		separator_2_2_1.setBounds(10, 597, 960, 10);
		panel_sr4.add(separator_2_2_1);
		
		JScrollPane scrollPane_1 = new JScrollPane();
		scrollPane_1.setBounds(65, 92, 850, 370);
		panel_sr4.add(scrollPane_1);
		
		tableFees = new JTable();
		tableFees.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableFees.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tableFees.setFillsViewportHeight(true);
		tableFees.setEnabled(false);
		scrollPane_1.setViewportView(tableFees);
		tableFees.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Course Code", "Course Name", "Units", "Fees (Php)"
			}
		));
		
		JLabel lblNewLabel_3_1_4_1_1_1 = new JLabel("Would you like to proceed with the Initial Payment?");
		lblNewLabel_3_1_4_1_1_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_4_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblNewLabel_3_1_4_1_1_1.setBounds(65, 483, 360, 25);
		panel_sr4.add(lblNewLabel_3_1_4_1_1_1);
		
		tfInPayment = new JTextField();
		tfInPayment.addKeyListener(new KeyAdapter() {
			@Override
			public void keyReleased(KeyEvent e) {
				
				if(tfInPayment.getText().isBlank()) {
					btnPay.setEnabled(false);
				} else {
					btnPay.setEnabled(true);
				}
			}
			@Override
			public void keyTyped(KeyEvent e) {
			    char c = e.getKeyChar();
			    
			    if (!Character.isDigit(c)) {
			        e.consume();
			    }
			}
		});
		tfInPayment.setEnabled(false);
		tfInPayment.setFont(new Font("Tahoma", Font.PLAIN, 14));
		tfInPayment.setColumns(10);
		tfInPayment.setBounds(158, 536, 152, 31);
		tfInPayment.setText("0");
		panel_sr4.add(tfInPayment);
		
		lblMin = new JLabel("Min. of Php 1000.00");
		lblMin.setEnabled(false);
		lblMin.setHorizontalAlignment(SwingConstants.CENTER);
		lblMin.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblMin.setBounds(168, 572, 125, 14);
		panel_sr4.add(lblMin);
		
		rdbtnYes = new JRadioButton("Yes");
		rdbtnYes.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				btnSubmit_1.setEnabled(false);
				lblAmount.setEnabled(true);
				tfInPayment.setEnabled(true);
				lblMin.setEnabled(true);
				tfInPayment.setText("");
				tfInPayment.requestFocus();
			}
		});
		buttonGroup.add(rdbtnYes);
		rdbtnYes.setBackground(new Color(255, 237, 223));
		rdbtnYes.setBounds(431, 483, 53, 23);
		panel_sr4.add(rdbtnYes);
		
		rdbtnNo = new JRadioButton("No");
		rdbtnNo.setSelected(true);
		rdbtnNo.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				btnSubmit_1.setEnabled(true);
				lblAmount.setEnabled(false);
				tfInPayment.setEnabled(false);
				lblMin.setEnabled(false);
				btnPay.setEnabled(false);
				tfInPayment.setText("0");
			}
		});
		buttonGroup.add(rdbtnNo);
		rdbtnNo.setBackground(new Color(255, 237, 223));
		rdbtnNo.setBounds(486, 483, 53, 23);
		panel_sr4.add(rdbtnNo);
		
		lblAmount = new JLabel("Amount");
		lblAmount.setEnabled(false);
		lblAmount.setVerticalAlignment(SwingConstants.TOP);
		lblAmount.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblAmount.setBounds(158, 515, 152, 25);
		panel_sr4.add(lblAmount);
		
		JScrollPane scrollPane_2 = new JScrollPane();
		scrollPane_2.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_NEVER);
		scrollPane_2.setBounds(720, 498, 195, 65);
		panel_sr4.add(scrollPane_2);
		
		tableTotalFees = new JTable();
		tableTotalFees.setBorder(new EtchedBorder(EtchedBorder.LOWERED, null, null));
		tableTotalFees.setFont(new Font("Tahoma", Font.PLAIN, 15));
		tableTotalFees.setFillsViewportHeight(true);
		tableTotalFees.setEnabled(false);
		tableTotalFees.setRowSelectionAllowed(false);
		scrollPane_2.setViewportView(tableTotalFees);
		tableTotalFees.setModel(new DefaultTableModel(
			new Object[][] {
			},
			new String[] {
				"Total Fees (Php)"
			}
		));
		
		
		//PAY
		btnPay = new RoundedButton("Pay");
		btnPay.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnPay.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnPay.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnPay.setBackground(new Color(102, 40, 0));
			}
		});
		btnPay.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				confirmInitialPayment();
			}
		});
		btnPay.setEnabled(false);
		btnPay.setForeground(Color.WHITE);
		btnPay.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		btnPay.setBackground(new Color(91, 44, 0));
		btnPay.setBounds(320, 536, 105, 31);
		panel_sr4.add(btnPay);
		
		JLabel lblNewLabel_3_1_4_1_1_1_1 = new JLabel("Miscellaneous Fees: Php 2000");
		lblNewLabel_3_1_4_1_1_1_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_3_1_4_1_1_1_1.setFont(new Font("Book Antiqua", Font.PLAIN, 15));
		lblNewLabel_3_1_4_1_1_1_1.setBounds(701, 470, 214, 25);
		panel_sr4.add(lblNewLabel_3_1_4_1_1_1_1);
		
		lblAOFProgram = new JLabel("");
		lblAOFProgram.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblAOFProgram.setBounds(65, 61, 410, 31);
		panel_sr4.add(lblAOFProgram);
		
		lblAOFSemester = new JLabel("");
		lblAOFSemester.setHorizontalAlignment(SwingConstants.TRAILING);
		lblAOFSemester.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblAOFSemester.setBounds(715, 61, 200, 31);
		panel_sr4.add(lblAOFSemester);
		
		lblAOFYearlvl = new JLabel("");
		lblAOFYearlvl.setHorizontalAlignment(SwingConstants.TRAILING);
		lblAOFYearlvl.setFont(new Font("Book Antiqua", Font.BOLD, 18));
		lblAOFYearlvl.setBounds(485, 61, 220, 31);
		panel_sr4.add(lblAOFYearlvl);
		
		JPanel panel_2 = new JPanel();
		panel_2.setBackground(new Color(91, 44, 0));
		panel_2.setBounds(0, 741, 1000, 20);
		contentPane.add(panel_2);
		
		JPanel panel = new JPanel();
		panel.setLayout(null);
		panel.setBackground(new Color(91, 44, 0));
		panel.setBounds(0, 0, 1000, 70);
		contentPane.add(panel);
		
		JPanel panel_1 = new JPanel();
		panel_1.setBackground(new Color(251, 220, 0));
		panel_1.setBounds(0, 65, 1000, 5);
		panel.add(panel_1);
		
		lblbtnBack = new JLabel("Back to Login");
		lblbtnBack.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				
				int backToLogin = JOptionPane.showConfirmDialog(null, "\n  Are you sure you want to exit? The information you  \n  entered will not be saved.  \n ", "Warning", JOptionPane.YES_NO_OPTION,
						  JOptionPane.PLAIN_MESSAGE);
		
				if(backToLogin == JOptionPane.YES_OPTION) {
					
					dispose();
					LoginPage.main(null);
				} else {
					
					return;
				}
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblbtnBack.setForeground(new Color(253, 247, 0));
				lblbtnBack.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); 
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblbtnBack.setForeground(new Color(255, 255, 128));
			}
		});
		lblbtnBack.setBackground(new Color(255, 255, 128));
		lblbtnBack.setHorizontalAlignment(SwingConstants.CENTER);
		lblbtnBack.setForeground(new Color(255, 255, 0));
		lblbtnBack.setFont(new Font("Bookman Old Style", Font.PLAIN, 14));
		lblbtnBack.setBounds(840, 23, 138, 23);
		panel.add(lblbtnBack);
		
		JLabel lblGColleges = new JLabel("Frances University");
		lblGColleges.setHorizontalAlignment(SwingConstants.LEFT);
		lblGColleges.setForeground(Color.WHITE);
		lblGColleges.setFont(new Font("Book Antiqua", Font.PLAIN, 22));
		lblGColleges.setBounds(71, 6, 338, 37);
		panel.add(lblGColleges);
		
		JLabel lblNewLabel_3_2 = new JLabel("");
		lblNewLabel_3_2.setIcon(new ImageIcon(RegistrationPage.class.getResource("/images/logo-small.png")));
		lblNewLabel_3_2.setBounds(14, 6, 55, 55);
		panel.add(lblNewLabel_3_2);
		
		JLabel lblNewLabel_3_1_5 = new JLabel("Institute of Technology");
		lblNewLabel_3_1_5.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1_5.setForeground(Color.WHITE);
		lblNewLabel_3_1_5.setFont(new Font("Bahnschrift", Font.PLAIN, 13));
		lblNewLabel_3_1_5.setBounds(71, 37, 160, 25);
		panel.add(lblNewLabel_3_1_5);
	}
}
