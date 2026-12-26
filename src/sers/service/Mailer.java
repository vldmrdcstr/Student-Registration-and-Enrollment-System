package sers.service;

import sers.util.AppConfig;

import java.util.Properties;

import jakarta.mail.Authenticator;
import jakarta.mail.Message;
import jakarta.mail.MessagingException;
import jakarta.mail.PasswordAuthentication;
import jakarta.mail.Session;
import jakarta.mail.Transport;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;

/** Sends the university's emails, using the mail.* settings in config.properties. */
public final class Mailer {

	private Mailer() {
	}

	public static boolean isConfigured() {
		return !AppConfig.get("mail.user", "").isEmpty() && !AppConfig.get("mail.password", "").isEmpty();
	}

	/** Sends one email and waits for the result. */
	public static void send(String to, String subject, String body) throws MessagingException {
		if (!isConfigured()) {
			throw new MessagingException("Email is not set up in config.properties");
		}
		String user = AppConfig.get("mail.user", "");
		String password = AppConfig.get("mail.password", "");

		Properties props = new Properties();
		props.put("mail.smtp.auth", "true");
		props.put("mail.smtp.starttls.enable", "true");
		props.put("mail.smtp.starttls.required", AppConfig.get("mail.tls", "true"));
		props.put("mail.smtp.host", AppConfig.get("mail.host", "smtp.gmail.com"));
		props.put("mail.smtp.port", AppConfig.get("mail.port", "587"));
		props.put("mail.smtp.connectiontimeout", "10000");
		props.put("mail.smtp.timeout", "10000");
		props.put("mail.smtp.writetimeout", "10000");

		Session session = Session.getInstance(props, new Authenticator() {
			@Override
			protected PasswordAuthentication getPasswordAuthentication() {
				return new PasswordAuthentication(user, password);
			}
		});
		Message message = new MimeMessage(session);
		message.setFrom(new InternetAddress(user));
		// While testing, mail.redirect sends everything to one inbox instead of to real students.
		message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(AppConfig.get("mail.redirect", to)));
		message.setSubject(subject);
		message.setText(body);
		Transport.send(message);
	}

	/** Sends one email without freezing the window. A failure is only logged. */
	public static void sendInBackground(String to, String subject, String body) {
		if (!isConfigured()) {
			System.err.println("Email not sent (not set up in config.properties): " + subject);
			return;
		}
		new Thread(() -> {
			try {
				send(to, subject, body);
			} catch (MessagingException e) {
				System.err.println("Email not sent: " + subject + " (" + e.getMessage() + ")");
			}
		}, "mail").start();
	}
}
