package com.csp.lbms.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

	private static final Logger log = LoggerFactory.getLogger(EmailService.class);

	private final JavaMailSender mailSender;

	@Value("${spring.mail.username}")
	private String fromEmail;

	EmailService(JavaMailSender mailSender) {
		this.mailSender = mailSender;
	}

	@Async
	public void sendWelcomeEmail(String toEmail, String username) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setFrom(fromEmail);
		msg.setTo(toEmail);
		msg.setSubject("Welcome to LibraVault!");
		msg.setText("Hello " + username + ",\n\nWelcome to LibraVault!\n\n— LibraVault Team");
		try {
			mailSender.send(msg);
		} catch (Exception e) {
			log.warn("Welcome email failed to {}: {}", toEmail, e.getMessage());
		}
	}

	@Async
	public void sendReservationReadyEmail(String toEmail, String username, String bookTitle) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setFrom(fromEmail);
		msg.setTo(toEmail);
		msg.setSubject("📚 Your Reserved Book is Available — LibraVault");
		msg.setText("Hello " + username + ",\n\nYour reserved book \"" + bookTitle
				+ "\" is now available. Please collect it within 24 hours.\n\n— LibraVault Team");
		try {
			mailSender.send(msg);
		} catch (Exception e) {
			log.warn("Reservation email failed to {}: {}", toEmail, e.getMessage());
		}
	}

	@Async
	public void sendOverdueReminderEmail(String toEmail, String username, String bookTitle, long daysOverdue,
			java.math.BigDecimal fine) {
		SimpleMailMessage msg = new SimpleMailMessage();
		msg.setFrom(fromEmail);
		msg.setTo(toEmail);
		msg.setSubject("⚠ Overdue Book Reminder — LibraVault");
		msg.setText(
				"Hello " + username + ",\n\n" + "The following book is overdue:\n\n" + "  Book:         " + bookTitle
						+ "\n" + "  Days Overdue: " + daysOverdue + "\n" + "  Fine:         ₹" + fine.toPlainString()
						+ "\n\n" + "Please return it to the library as soon as possible.\n\n" + "— LibraVault Team");
		try {
			mailSender.send(msg);
		} catch (Exception e) {
			log.warn("Overdue email failed to {}: {}", toEmail, e.getMessage());
		}
	}
}