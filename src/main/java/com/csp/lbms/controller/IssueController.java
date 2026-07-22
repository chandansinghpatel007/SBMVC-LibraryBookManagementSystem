package com.csp.lbms.controller;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.Book;
import com.csp.lbms.entity.IssueRecord;
import com.csp.lbms.entity.IssueRecord.IssueStatus;
import com.csp.lbms.entity.Reservation;
import com.csp.lbms.entity.Reservation.ReservationStatus;
import com.csp.lbms.entity.User;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReservationRepository;
import com.csp.lbms.repository.UserRepository;
import com.csp.lbms.service.AuditService;
import com.csp.lbms.service.EmailService;
import com.csp.lbms.service.FineService;

@Controller
public class IssueController {

	private final IssueRecordRepository issueRepo;
	private final BookRepository bookRepo;
	private final UserRepository userRepo;
	private final ReservationRepository reservationRepo;
	private final AuditService auditService;
	private final EmailService emailService;
	private final FineService fineService;

	IssueController(IssueRecordRepository issueRepo, BookRepository bookRepo, UserRepository userRepo,
			ReservationRepository reservationRepo, AuditService auditService, EmailService emailService,
			FineService fineService) {
		this.issueRepo = issueRepo;
		this.bookRepo = bookRepo;
		this.userRepo = userRepo;
		this.reservationRepo = reservationRepo;
		this.auditService = auditService;
		this.emailService = emailService;
		this.fineService = fineService;
	}

	// ── ADMIN: View all issue records ─────────────────────────

	@GetMapping("/admin/issues")
	public String viewAllIssues(Model model) {
		List<IssueRecord> allIssues = issueRepo
				.findAll(org.springframework.data.domain.Sort.by("issueDate").descending());

		List<Book> availableBooks = bookRepo.findByAvailabilityTrue();

		Map<Long, BigDecimal> fineMap = allIssues.stream().filter(r -> r.getId() != null)
				.collect(Collectors.toMap(IssueRecord::getId, fineService::calculateFine));

		model.addAttribute("issues", allIssues);
		model.addAttribute("availableBooks", availableBooks);
		model.addAttribute("users", userRepo.findAll());
		model.addAttribute("overdueCount", issueRepo.countByStatus(IssueStatus.OVERDUE));
		model.addAttribute("fineMap", fineMap);

		return "admin-issues";
	}

	@PostMapping("/admin/processIssue")
	public String processIssue(@RequestParam(required = false) String bookId,
			@RequestParam(required = false) String userId, Authentication auth, RedirectAttributes ra) {

		if (bookId == null || bookId.isBlank() || userId == null || userId.isBlank()) {
			ra.addFlashAttribute("flashError", "Please select both a book and a user before issuing.");
			return "redirect:/admin/issues";
		}

		Long parsedBookId;
		Long parsedUserId;
		try {
			parsedBookId = Long.valueOf(bookId);
			parsedUserId = Long.valueOf(userId);
		} catch (NumberFormatException e) {
			ra.addFlashAttribute("flashError", "Invalid book or user selection.");
			return "redirect:/admin/issues";
		}

		Book book = bookRepo.findById(parsedBookId).orElse(null);
		User user = userRepo.findById(parsedUserId).orElse(null);

		if (book == null || user == null) {
			ra.addFlashAttribute("flashError", "Invalid book or user selection.");
			return "redirect:/admin/issues";
		}

		if (!book.getAvailability()) {
			ra.addFlashAttribute("flashError", "'" + book.getTitle() + "' is already issued.");
			return "redirect:/admin/issues";
		}

		IssueRecord record = new IssueRecord();
		record.setBook(book);
		record.setUser(user);
		record.setIssueDate(LocalDate.now());
		record.setDueDate(LocalDate.now().plusDays(14));
		record.setStatus(IssueStatus.ISSUED);
		issueRepo.save(record);

		book.setAvailability(false);
		bookRepo.save(book);

		reservationRepo.findByBookAndStatus(book, ReservationStatus.READY).stream()
				.filter(r -> r.getUser().getId().equals(user.getId())).findFirst().ifPresent(r -> {
					r.setStatus(ReservationStatus.FULFILLED);
					reservationRepo.save(r);
				});

		auditService.info(auth.getName(), "BOOK_ISSUED", "Issued '" + book.getTitle() + "' to " + user.getUsername());

		ra.addFlashAttribute("flashMessage",
				"'" + book.getTitle() + "' issued to " + user.getUsername() + " (due: " + record.getDueDate() + ")");
		return "redirect:/admin/issues";
	}

	// ── ADMIN: Return a book ──────────────────────────────────

	@PostMapping("/returnBook/{issueId}")
	public String returnBook(@PathVariable Long issueId, Authentication auth, RedirectAttributes ra) {

		IssueRecord record = issueRepo.findById(issueId).orElse(null);
		if (record == null) {
			ra.addFlashAttribute("flashError", "Issue record not found.");
			return "redirect:/admin/issues";
		}

		record.setReturnDate(LocalDate.now());
		record.setStatus(IssueStatus.RETURNED);
		issueRepo.save(record);

		Book book = record.getBook();
		book.setAvailability(true);
		bookRepo.save(book);

		auditService.info(auth.getName(), "BOOK_RETURNED",
				"'" + book.getTitle() + "' returned by " + record.getUser().getUsername());

		// ✅ Notify next reservation holder if any
		Optional<Reservation> next = reservationRepo.findFirstByBookAndStatusOrderByReservedAtAsc(book,
				ReservationStatus.PENDING);

		if (next.isPresent()) {
			Reservation res = next.get();
			res.setStatus(ReservationStatus.READY);
			res.setExpiresAt(LocalDateTime.now().plusHours(24));
			reservationRepo.save(res);

			// Hold book for reserved user
			book.setAvailability(false);
			bookRepo.save(book);

			String email = res.getUser().getEmail();
			if (email != null && !email.isBlank()) {
				emailService.sendReservationReadyEmail(email, res.getUser().getUsername(), book.getTitle());
			}
			ra.addFlashAttribute("flashMessage",
					"Returned and reserved copy notified to " + res.getUser().getUsername() + "!");
		} else {
			ra.addFlashAttribute("flashMessage", "'" + book.getTitle() + "' returned successfully.");
		}
		return "redirect:/admin/issues";
	}

	// ── USER: My borrowed books + reservations ────────────────

	@GetMapping("/myBooks")
	public String myBooks(Model model, Authentication auth) {
		User user = userRepo.findByUsername(auth.getName());

		List<IssueRecord> issues = issueRepo.findByUser(user).stream().sorted((a, b) -> {
			if (a.getIssueDate() == null)
				return 1;
			if (b.getIssueDate() == null)
				return -1;
			return b.getIssueDate().compareTo(a.getIssueDate());
		}).collect(java.util.stream.Collectors.toList());

		List<Reservation> reservations = reservationRepo.findByUser(user).stream()
				.sorted((a, b) -> {
					int ra = statusRank(a.getStatus()), rb = statusRank(b.getStatus());
					if (ra != rb)
						return Integer.compare(ra, rb);
					if (a.getReservedAt() == null)
						return 1;
					if (b.getReservedAt() == null)
						return -1;
					return b.getReservedAt().compareTo(a.getReservedAt());
				}).collect(java.util.stream.Collectors.toList());

		model.addAttribute("myIssues", issues);
		model.addAttribute("myReservations", reservations);

		Map<Long, BigDecimal> fineMap = issues.stream().filter(r -> r.getId() != null)
				.collect(Collectors.toMap(IssueRecord::getId, fineService::calculateFine));
		model.addAttribute("fineMap", fineMap);

		return "my-books";
	}

	private int statusRank(Reservation.ReservationStatus s) {
		if (s == null)
			return 99;
		switch (s) {
		case READY:
			return 0;
		case PENDING:
			return 1;
		case FULFILLED:
			return 2;
		case EXPIRED:
			return 3;
		case CANCELLED:
			return 4;
		default:
			return 5;
		}
	}
}