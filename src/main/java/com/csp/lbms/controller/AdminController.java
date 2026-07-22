package com.csp.lbms.controller;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import com.csp.lbms.entity.AuditLog;
import com.csp.lbms.entity.IssueRecord.IssueStatus;
import com.csp.lbms.entity.Reservation.ReservationStatus;
import com.csp.lbms.repository.AuditLogRepository;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReservationRepository;
import com.csp.lbms.repository.UserRepository;

@Controller
public class AdminController {

	private final BookRepository bookRepo;
	private final UserRepository userRepo;
	private final IssueRecordRepository issueRepo;
	private final ReservationRepository reservationRepo;
	private final AuditLogRepository auditLogRepo;

	AdminController(BookRepository bookRepo, UserRepository userRepo, IssueRecordRepository issueRepo,
			ReservationRepository reservationRepo, AuditLogRepository auditLogRepo) {
		this.bookRepo = bookRepo;
		this.userRepo = userRepo;
		this.issueRepo = issueRepo;
		this.reservationRepo = reservationRepo;
		this.auditLogRepo = auditLogRepo;
	}

	// ── Reports ───────────────────────────────────────────────

	@GetMapping("/admin/reports")
	public String reports(Model model) {
		model.addAttribute("totalBooks", bookRepo.count());
		model.addAttribute("availableBooks", bookRepo.countByAvailability(true));
		model.addAttribute("issuedBooks", bookRepo.countByAvailability(false));
		model.addAttribute("totalUsers", userRepo.count());
		model.addAttribute("totalAdmins", userRepo.countByRole("ROLE_ADMIN"));
		model.addAttribute("totalMembers", userRepo.countByRole("ROLE_USER"));
		model.addAttribute("totalIssues", issueRepo.count());
		model.addAttribute("overdueCount", issueRepo.countByStatus(IssueStatus.OVERDUE));
		model.addAttribute("returnedCount", issueRepo.countByStatus(IssueStatus.RETURNED));
		model.addAttribute("activeIssues", issueRepo.countByStatus(IssueStatus.ISSUED));
		model.addAttribute("pendingReservations", reservationRepo.countByStatus(ReservationStatus.PENDING));
		model.addAttribute("genreStats", bookRepo.countByGenre());
		return "admin-reports";
	}

	// ── Reservations ──────────────────────────────────────────

	@GetMapping("/admin/reservations")
	public String viewReservations(Model model) {
		model.addAttribute("reservations", reservationRepo.findAll());
		model.addAttribute("pendingCount", reservationRepo.countByStatus(ReservationStatus.PENDING));
		model.addAttribute("readyCount", reservationRepo.countByStatus(ReservationStatus.READY));
		model.addAttribute("fulfilledCount", reservationRepo.countByStatus(ReservationStatus.FULFILLED));
		model.addAttribute("expiredCount", reservationRepo.countByStatus(ReservationStatus.EXPIRED)
				+ reservationRepo.countByStatus(ReservationStatus.CANCELLED));
		return "admin-reservations";
	}

	// ── Audit Logs ────────────────────────────────────────────

	@GetMapping("/admin/auditLogs")
	public String viewAuditLogs(Model model, @RequestParam(defaultValue = "1") int page) {
		Pageable pageable = PageRequest.of(page - 1, 20, Sort.by("timestamp").descending());
		Page<AuditLog> logs = auditLogRepo.findAllByOrderByTimestampDesc(pageable);
		model.addAttribute("logs", logs);
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", logs.getTotalPages());
		return "admin-audit-logs";
	}
}