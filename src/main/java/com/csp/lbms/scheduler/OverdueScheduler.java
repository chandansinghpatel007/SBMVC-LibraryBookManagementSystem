package com.csp.lbms.scheduler;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.List;

import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import com.csp.lbms.entity.IssueRecord;
import com.csp.lbms.entity.IssueRecord.IssueStatus;
import com.csp.lbms.entity.Reservation;
import com.csp.lbms.entity.Reservation.ReservationStatus;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReservationRepository;
import com.csp.lbms.service.EmailService;
import com.csp.lbms.service.FineService;

@Component
public class OverdueScheduler {

	private final IssueRecordRepository issueRepo;
	private final ReservationRepository reservationRepo;
	private final BookRepository bookRepo;
	private final EmailService emailService;
	private final FineService fineService;

	OverdueScheduler(IssueRecordRepository issueRepo, ReservationRepository reservationRepo, BookRepository bookRepo,
			EmailService emailService, FineService fineService) {
		this.issueRepo = issueRepo;
		this.reservationRepo = reservationRepo;
		this.bookRepo = bookRepo;
		this.emailService = emailService;
		this.fineService = fineService;
	}

	// ── Every day at midnight: mark overdue, send reminder email ────────────

	@Scheduled(cron = "0 0 0 * * *")
	public void markOverdueAndNotify() {
		List<IssueRecord> overdueList = issueRepo.findByDueDateBeforeAndStatus(LocalDate.now(), IssueStatus.ISSUED);

		for (IssueRecord record : overdueList) {
			
			record.setStatus(IssueStatus.OVERDUE);

			String email = record.getUser() != null ? record.getUser().getEmail() : null;
			if (email != null && !email.isBlank()) {

				BigDecimal fine = fineService.calculateFine(record);

				long daysOverdue = record.getDueDate() != null
						? ChronoUnit.DAYS.between(record.getDueDate(), LocalDate.now())
						: 0L;

				emailService.sendOverdueReminderEmail(email, record.getUser().getUsername(),
						record.getBook().getTitle(), daysOverdue, fine);
			}
		}

		issueRepo.saveAll(overdueList);

		if (!overdueList.isEmpty()) {
			System.out.printf("[Scheduler] Marked %d issue(s) as OVERDUE.%n", overdueList.size());
		}
	}

	// ── Every hour: expire READY reservations not collected within 24h ───────

	@Scheduled(cron = "0 0 * * * *")
	public void expireReadyReservations() {
		List<Reservation> expired = reservationRepo.findByStatusAndExpiresAtBefore(ReservationStatus.READY,
				LocalDateTime.now());

		for (Reservation res : expired) {
			res.setStatus(ReservationStatus.EXPIRED);
			var book = res.getBook();
			book.setAvailability(true);
			bookRepo.save(book);
		}

		reservationRepo.saveAll(expired);

		if (!expired.isEmpty()) {
			System.out.printf("[Scheduler] Expired %d reservation(s).%n", expired.size());
		}
	}
}