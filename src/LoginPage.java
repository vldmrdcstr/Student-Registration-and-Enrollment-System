import java.awt.EventQueue;

import javax.swing.JFrame;
import javax.swing.JPanel;
import java.awt.Color;
import java.awt.Cursor;

import javax.swing.JLabel;
import javax.swing.JOptionPane;

import java.awt.Font;
import javax.swing.SwingConstants;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

import javax.swing.JTextField;
import javax.swing.JPasswordField;
import javax.swing.JButton;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Arrays;
import java.util.Properties;
import java.awt.event.ActionListener;
import java.awt.event.ActionEvent;
import javax.swing.ImageIcon;
import java.awt.Toolkit;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import javax.swing.JLayeredPane;
import java.awt.CardLayout;
import javax.swing.JSeparator;
import java.util.Random;


public class LoginPage {

	private JFrame frameLogin;
	private JTextField tfUname;
	private JPasswordField pfPassword;
	private JTextField tfFPUsername;
	private JTextField tfVerificationCode;
	JButton btnSignIn;
	JPanel panel_3, panel_4, panel_4_1;
	JLayeredPane layeredPane;
	String studentID, studentPass, uniqueCode;
	

	/**
	 * Launch the application.
	 */
	public static void main(String[] args) {
		EventQueue.invokeLater(new Runnable() {
			public void run() {
				try {
					LoginPage window = new LoginPage();
					window.frameLogin.setVisible(true);
				} catch (Exception e) {
					e.printStackTrace();
				}
			}
		});
	}

	Connection con;
	PreparedStatement pst;
	ResultSet rs;
	
	public void switchPanel(JPanel panel) {
		layeredPane.removeAll();
		layeredPane.add(panel);
		layeredPane.repaint();
		layeredPane.revalidate();
	}
	
	public void sendEmail(String subject, String body) {
		
		String host = "smtp.gmail.com";
        final String username = "school@example.com";
        final String password = "REMOVED-FROM-HISTORY"; 
        
        String recipient = "me@example.com";


        // Set up properties for SMTP
        Properties props = new Properties();
        props.put("mail.smtp.auth", "true");
        props.put("mail.smtp.starttls.enable", "true");
        props.put("mail.smtp.host", host);
        props.put("mail.smtp.port", "587");

        // Create the session
        try {
            Session session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(username, password);
                }
            });

            // Create the message
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(username));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(recipient));
            message.setSubject(subject);
            message.setText(body);

            // Send the message
            Transport.send(message);
        } catch (MessagingException e) {
            e.printStackTrace();
        }
    }
	
	public static String generateRandomCode() {
        Random random = new Random();
        int code = 10000 + random.nextInt(90000);  
        return String.valueOf(code);  
    }
	
	public void connectDB() { 
		try {

			Class.forName("org.postgresql.Driver");
			con = DriverManager.getConnection("jdbc:postgresql://localhost:5432/FinalProjectOOP","postgres", "REMOVED-FROM-HISTORY");
			
		} catch (SQLException sqle) {
	
		} catch (ClassNotFoundException cnfe) {
			
		}
	}
	
	/**
	 * Create the application.
	 */
	public LoginPage() {
		initialize();
	}

	/**
	 * Initialize the contents of the frame.
	 */
	private void initialize() {
		frameLogin = new JFrame();
		frameLogin.setIconImage(Toolkit.getDefaultToolkit().getImage("C:\\Projects\\SCHOOL\\CS 211 & CS 121\\CS 211\\Images\\FrancesLogo.png"));
		frameLogin.setResizable(false);
		frameLogin.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		frameLogin.setTitle("Frances University (Login Page)");
		frameLogin.getContentPane().setBackground(new Color(255, 237, 223));
		frameLogin.setBounds(350, 100, 1200, 800);
		frameLogin.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
		frameLogin.getContentPane().setLayout(null);
		frameLogin.setLocationRelativeTo(null);
		
		layeredPane = new JLayeredPane();
		layeredPane.setBounds(387, 196, 409, 369);
		frameLogin.getContentPane().add(layeredPane);
		layeredPane.setLayout(new CardLayout(0, 0));
		
		panel_3 = new RoundedPanel(20);
		layeredPane.add(panel_3, "name_1068099388722400");
		panel_3.setBackground(new Color(161, 137, 131, 150));
		panel_3.setLayout(null);
		
		pfPassword = new JPasswordField();
		pfPassword.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				 if (e.getKeyCode() == KeyEvent.VK_ENTER) {
			            btnSignIn.doClick();
				 }
			}
		});
		pfPassword.setBounds(150, 194, 199, 27);
		panel_3.add(pfPassword);
		
		tfUname = new JTextField();
		tfUname.addKeyListener(new KeyAdapter() {
			@Override
			public void keyPressed(KeyEvent e) {
				 if (e.getKeyCode() == KeyEvent.VK_ENTER) {
			            btnSignIn.doClick();
				 }
			}
		});
		tfUname.setBounds(150, 144, 199, 27);
		panel_3.add(tfUname);
		tfUname.setColumns(10);
		
		btnSignIn = new RoundedButton("Sign in");
		btnSignIn.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnSignIn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnSignIn.setBackground(new Color(110, 50, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnSignIn.setBackground(new Color(102, 40, 0));
			}
		});
		btnSignIn.setBounds(160, 270, 89, 27);
		panel_3.add(btnSignIn);
		btnSignIn.addActionListener(new ActionListener() {
		    public void actionPerformed(ActionEvent e) {
		        String username = tfUname.getText();
		        char[] password = pfPassword.getPassword();

		        if (username.isEmpty() || password.length == 0) {
		            JOptionPane.showMessageDialog(null, "Username and Password are required", "Error", JOptionPane.INFORMATION_MESSAGE);
		            tfUname.requestFocus();
		            return;
		        }

		        if (username.equals("admin") && Arrays.equals(password, "admin123".toCharArray())) {
		            tfUname.setText("");
		            pfPassword.setText("");
		            JOptionPane.showMessageDialog(null, "Login Successful", "Success", JOptionPane.INFORMATION_MESSAGE);
		            
		            Admin.main(null);
		            frameLogin.dispose();
		        } 
		        else {
		            try {
		            	
		                connectDB();
		                String getCredentials = "SELECT * FROM Applicants WHERE studID = ? AND studPass = ?";
		                pst = con.prepareStatement(getCredentials);

		                pst.setString(1, username);
		                pst.setString(2, new String(password));
		                
		                rs = pst.executeQuery();

		                if (rs.next()) {
		                    String studentID = rs.getString("studID");
		                    String firstname = rs.getString("fname");
		                    String middlename = rs.getString("mname");
		                    String lastname = rs.getString("lname");
		                    String fullname = lastname + ", " + firstname + " " + middlename.substring(0,1) + ".";
		                    String block = rs.getString("block");
		                    String type = rs.getString("type");
		                    String program = rs.getString("program");
		                    String yearlvl = rs.getString("yearlvl");
		                    String programYear = String.valueOf(program.charAt(0)) + program.charAt(program.indexOf(" ") + 4) + " " 
		                    								  + program.substring(program.indexOf("Science") + "Science".length()).trim() + " - "
		                    								  + yearlvl.substring(0,8);
		                   String semester = rs.getString("semester");
		                   String regStatus = rs.getString("regStatus");
		                   
						
		                    tfUname.setText("");
		                    pfPassword.setText("");
		                    JOptionPane.showMessageDialog(null, "Login Successful", "Success", JOptionPane.INFORMATION_MESSAGE);

		                    Student studentInterface = new Student(fullname, studentID, block, type, semester, programYear, program, regStatus);
		                    studentInterface.setVisible(true);
		                    frameLogin.dispose();
		                    
		                } else {
		                    JOptionPane.showMessageDialog(null, "Invalid username or password", "Error", JOptionPane.INFORMATION_MESSAGE);
		                    tfUname.setText("");
		                    pfPassword.setText("");
		                    tfUname.requestFocus();
		                    return;
		                }
		            } catch (SQLException sqle) {
		                JOptionPane.showMessageDialog(null, "Database connection error: " + sqle.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
		            }
					
				}
				
			}
		});
		btnSignIn.setBackground(new Color(102, 40, 0));
		btnSignIn.setForeground(new Color(255, 255, 255));
		btnSignIn.setFont(new Font("Book Antiqua", Font.BOLD, 14));
		
		JLabel lblNewLabel_2 = new JLabel("Password:");
		lblNewLabel_2.setForeground(new Color(255, 255, 255));
		lblNewLabel_2.setBounds(39, 199, 95, 14);
		panel_3.add(lblNewLabel_2);
		lblNewLabel_2.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_2.setFont(new Font("Book Antiqua", Font.BOLD, 15));
		
		JLabel lblNewLabel_1 = new JLabel("Username:");
		lblNewLabel_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_1.setBounds(49, 149, 87, 15);
		panel_3.add(lblNewLabel_1);
		lblNewLabel_1.setHorizontalAlignment(SwingConstants.TRAILING);
		lblNewLabel_1.setFont(new Font("Book Antiqua", Font.BOLD, 15));
		
		JLabel lblNewLabel = new JLabel("Login");
		lblNewLabel.setForeground(new Color(255, 255, 255));
		lblNewLabel.setBounds(138, 54, 133, 37);
		panel_3.add(lblNewLabel);
		lblNewLabel.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel.setFont(new Font("Book Antiqua", Font.BOLD, 31));
		
		JLabel lblForgetPass = new JLabel("Forgot Password");
		lblForgetPass.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPanel(panel_4);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblForgetPass.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblForgetPass.setForeground(new Color(250, 200, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblForgetPass.setForeground(Color.WHITE);
			}
		});
		lblForgetPass.setHorizontalAlignment(SwingConstants.CENTER);
		lblForgetPass.setForeground(Color.WHITE);
		lblForgetPass.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblForgetPass.setBounds(147, 310, 114, 29);
		panel_3.add(lblForgetPass);
		
		panel_4 = new RoundedPanel(20);
		panel_4.setBackground(new Color(0, 0, 0, 150));
		layeredPane.add(panel_4, "name_1068174115715800");
		panel_4.setLayout(null);
		
		JLabel lblForgotYourPassword = new JLabel("Forgot your password?");
		lblForgotYourPassword.setHorizontalAlignment(SwingConstants.CENTER);
		lblForgotYourPassword.setForeground(Color.WHITE);
		lblForgotYourPassword.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblForgotYourPassword.setBounds(74, 50, 260, 37);
		panel_4.add(lblForgotYourPassword);
		
		JLabel lblBackToLogin = new JLabel("Back to Login");
		lblBackToLogin.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPanel(panel_3);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblBackToLogin.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblBackToLogin.setForeground(new Color(250, 200, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblBackToLogin.setForeground(Color.WHITE);
			}
		});
		lblBackToLogin.setHorizontalAlignment(SwingConstants.CENTER);
		lblBackToLogin.setForeground(Color.WHITE);
		lblBackToLogin.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblBackToLogin.setBounds(147, 310, 114, 29);
		panel_4.add(lblBackToLogin);
		
		JLabel lblNewLabel_4 = new JLabel("Enter your username/student ID and we will");
		lblNewLabel_4.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_4.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4.setForeground(new Color(192, 192, 192));
		lblNewLabel_4.setBounds(74, 111, 260, 15);
		panel_4.add(lblNewLabel_4);
		
		JLabel lblNewLabel_4_1 = new JLabel("send you a verification code in your email.");
		lblNewLabel_4_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1.setForeground(new Color(192, 192, 192));
		lblNewLabel_4_1.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_4_1.setBounds(74, 129, 260, 15);
		panel_4.add(lblNewLabel_4_1);
		
		JSeparator separator = new JSeparator();
		separator.setBounds(54, 98, 300, 2);
		panel_4.add(separator);
		
		tfFPUsername = new JTextField();
		tfFPUsername.setColumns(10);
		tfFPUsername.setBounds(89, 170, 230, 30);
		panel_4.add(tfFPUsername);
		
		JLabel lblNewLabel_6 = new JLabel("Username/ Student ID");
		lblNewLabel_6.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_6.setForeground(new Color(192, 192, 192));
		lblNewLabel_6.setBackground(new Color(192, 192, 192));
		lblNewLabel_6.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_6.setBounds(139, 210, 130, 14);
		panel_4.add(lblNewLabel_6);
		
		RoundedButton btnSendCode = new RoundedButton("Send Code");
		btnSendCode.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnSendCode.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnSendCode.setBackground(new Color(251, 220, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnSendCode.setBackground(new Color(250, 200, 0));
			}
		});
		btnSendCode.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				String username = tfFPUsername.getText();
				
				if(tfFPUsername.getText().isEmpty()) {
	                JOptionPane.showMessageDialog(null, "Please enter your username/studentID");
	                return;
				} else {
					
					try {
		                connectDB();
		                String getCredentials = "SELECT * FROM Applicants WHERE studID = ?;";
		                pst = con.prepareStatement(getCredentials);

		                pst.setString(1, username);
		                
		                rs = pst.executeQuery();

		                if (rs.next()) {
		                	
		                    studentID = rs.getString("studID");
		                    studentPass = rs.getString("studPass");
						
		                    tfFPUsername.setText("");
		                    
		                    uniqueCode = generateRandomCode();
		                    
		                    String message = "Here is your unique 5-digit code: "+uniqueCode+". Please use this code for the intended purpose as per our previous communication.\n\n"
		                    		+ "If you have any questions or encounter any issues, feel free to reach out to us.\n\n"
		                    		+ "Thank you!\n\n"
		                    		+ "Best regards,\n"
		                    		+ "Frances Univerity";
		                    
		                    sendEmail("Your Unique 5-digit code", message);
		                    
			                JOptionPane.showMessageDialog(null, "Please check your email for your unique 5-digit code.");
		                    
		    				switchPanel(panel_4_1);
		                    
		                } else {
		                    JOptionPane.showMessageDialog(null, "This username does not exist");
		                    tfFPUsername.setText("");
		                    tfFPUsername.requestFocus();
		                    return;
		                }
		                
		            } catch (SQLException sqle) {
		                JOptionPane.showMessageDialog(null, "Database connection error: " + sqle.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
		            }
				}
				
			}
		});
		btnSendCode.setForeground(new Color(102, 40, 0));
		btnSendCode.setBackground(new Color(250, 200, 0));
		btnSendCode.setBounds(154, 240, 100, 23);
		panel_4.add(btnSendCode);
		
		panel_4_1 = new RoundedPanel(20);
		panel_4_1.setLayout(null);
		panel_4_1.setBackground(new Color(0, 0, 0, 150));
		layeredPane.add(panel_4_1, "name_1069970575952900");
		
		JLabel lblForgotYourPassword_1 = new JLabel("Forgot your password?");
		lblForgotYourPassword_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblForgotYourPassword_1.setForeground(Color.WHITE);
		lblForgotYourPassword_1.setFont(new Font("Book Antiqua", Font.BOLD, 25));
		lblForgotYourPassword_1.setBounds(74, 50, 260, 37);
		panel_4_1.add(lblForgotYourPassword_1);
		
		JLabel lblBackToLogin_1 = new JLabel("Back to Login");
		lblBackToLogin_1.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseClicked(MouseEvent e) {
				switchPanel(panel_3);
			}
			@Override
			public void mouseEntered(MouseEvent e) {
				lblBackToLogin_1.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				lblBackToLogin_1.setForeground(new Color(250, 200, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				lblBackToLogin_1.setForeground(Color.WHITE);
			}
		});
		lblBackToLogin_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblBackToLogin_1.setForeground(Color.WHITE);
		lblBackToLogin_1.setFont(new Font("Book Antiqua", Font.PLAIN, 13));
		lblBackToLogin_1.setBounds(147, 310, 114, 29);
		panel_4_1.add(lblBackToLogin_1);
		
		JLabel lblNewLabel_4_2 = new JLabel("Enter the 5-digit verification code we sent");
		lblNewLabel_4_2.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_2.setForeground(Color.LIGHT_GRAY);
		lblNewLabel_4_2.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_4_2.setBounds(74, 111, 260, 15);
		panel_4_1.add(lblNewLabel_4_2);
		
		JLabel lblNewLabel_4_1_1 = new JLabel("to your email.");
		lblNewLabel_4_1_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_4_1_1.setForeground(Color.LIGHT_GRAY);
		lblNewLabel_4_1_1.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_4_1_1.setBounds(74, 129, 260, 15);
		panel_4_1.add(lblNewLabel_4_1_1);
		
		JSeparator separator_1 = new JSeparator();
		separator_1.setBounds(54, 98, 300, 2);
		panel_4_1.add(separator_1);
		
		tfVerificationCode = new JTextField();
		tfVerificationCode.setColumns(10);
		tfVerificationCode.setBounds(89, 170, 230, 30);
		panel_4_1.add(tfVerificationCode);
		
		JLabel lblNewLabel_6_1 = new JLabel("Verification Code");
		lblNewLabel_6_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_6_1.setForeground(Color.LIGHT_GRAY);
		lblNewLabel_6_1.setFont(new Font("Tahoma", Font.PLAIN, 12));
		lblNewLabel_6_1.setBackground(Color.LIGHT_GRAY);
		lblNewLabel_6_1.setBounds(139, 210, 130, 14);
		panel_4_1.add(lblNewLabel_6_1);
		
		RoundedButton btnConfirmCode = new RoundedButton("Confirm");
		btnConfirmCode.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				if(tfVerificationCode.getText().equals(uniqueCode)) {
					
					String message = "Dear Student,\n\n"
							+ "Congratulations! Your verification code has been successfully verified.\n\n"
							+ "Here are your credentials to access your account:\n\n"
							+ "Username: "+studentID+"\n"
							+ "Password: "+studentPass+"\n"
							+ "Please make sure to keep your credentials secure. If you did not request this verification, or if you encounter any issues, please reach out to us immediately.\n\n"
							+ "Thank you for your attention, and we look forward to serving you!\n\n"
							+ "Best regards,\n"
							+ "Frances University";
                    
                    sendEmail("Verification Successful – Your Credentials", message);
                    
	                JOptionPane.showMessageDialog(null, "Verification Successful!. Please checck your email for your credentials");
                    
    				switchPanel(panel_3);
    				
				} else {
					
	                JOptionPane.showMessageDialog(null, "Input mismatch. Please try again.");
	                return;
				}
				
			}
		});
		btnConfirmCode.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnConfirmCode.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnConfirmCode.setBackground(new Color(251, 220, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnConfirmCode.setBackground(new Color(250, 200, 0));
			}
		});
		btnConfirmCode.setForeground(new Color(102, 40, 0));
		btnConfirmCode.setBackground(new Color(250, 200, 0));
		btnConfirmCode.setBounds(154, 240, 100, 23);
		panel_4_1.add(btnConfirmCode);
		
		JLabel lblNewLabel_5 = new JLabel("");
		lblNewLabel_5.setIcon(new ImageIcon("C:\\Projects\\SCHOOL\\CS 211 & CS 121\\CS 211\\Images\\LoginBG.jpg"));
		lblNewLabel_5.setBounds(0, 70, 1184, 671);
		frameLogin.getContentPane().add(lblNewLabel_5);
		
		JPanel panel = new JPanel();
		panel.setBackground(new Color(91, 44, 0));
		panel.setBounds(0, 0, 1184, 70);
		frameLogin.getContentPane().add(panel);
		panel.setLayout(null);
		
		JButton btnSignUp = new RoundedButton("Apply Now!");
		btnSignUp.addMouseListener(new MouseAdapter() {
			@Override
			public void mouseEntered(MouseEvent e) {
				btnSignUp.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
				btnSignUp.setBackground(new Color(251, 220, 0));
			}
			@Override
			public void mouseExited(MouseEvent e) {
				btnSignUp.setBackground(new Color(250, 200, 0));
			}
		});
		btnSignUp.addActionListener(new ActionListener() {
			public void actionPerformed(ActionEvent e) {
				
				StudentRegistration.main(null);
				frameLogin.dispose();
			}
		});
		btnSignUp.setBackground(new Color(250, 200, 0));
		btnSignUp.setForeground(new Color(102, 40, 0));
		btnSignUp.setBounds(1070, 23, 100, 23);
		panel.add(btnSignUp);
		
		JLabel lblNewLabel_2_1 = new JLabel("Student Registration");
		lblNewLabel_2_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_2_1.setBounds(904, 22, 160, 23);
		panel.add(lblNewLabel_2_1);
		lblNewLabel_2_1.setHorizontalAlignment(SwingConstants.CENTER);
		lblNewLabel_2_1.setFont(new Font("Bookman Old Style", Font.PLAIN, 13));
		
		JLabel lblGColleges = new JLabel("Frances University");
		lblGColleges.setForeground(new Color(255, 255, 255));
		lblGColleges.setHorizontalAlignment(SwingConstants.LEFT);
		lblGColleges.setFont(new Font("Book Antiqua", Font.PLAIN, 22));
		lblGColleges.setBounds(71, 6, 338, 37);
		panel.add(lblGColleges);
		
		JPanel panel_1 = new JPanel();
		panel_1.setBackground(new Color(251, 220, 0));
		panel_1.setBounds(0, 65, 1184, 5);
		panel.add(panel_1);
		
		JLabel lblNewLabel_3 = new JLabel("");
		lblNewLabel_3.setIcon(new ImageIcon("C:\\Projects\\SCHOOL\\CS 211 & CS 121\\CS 211\\Images\\FrancesLogoIcon.png"));
		lblNewLabel_3.setBounds(14, 6, 55, 55);
		panel.add(lblNewLabel_3);
		
		JLabel lblNewLabel_3_1 = new JLabel("Institute of Technology");
		lblNewLabel_3_1.setVerticalAlignment(SwingConstants.TOP);
		lblNewLabel_3_1.setForeground(new Color(255, 255, 255));
		lblNewLabel_3_1.setFont(new Font("Bahnschrift", Font.PLAIN, 13));
		lblNewLabel_3_1.setBounds(71, 37, 160, 25);
		panel.add(lblNewLabel_3_1);
		
		JPanel panel_2 = new JPanel();
		panel_2.setBackground(new Color(91, 44, 0));
		panel_2.setBounds(0, 741, 1184, 20);
		frameLogin.getContentPane().add(panel_2);
	}
}
