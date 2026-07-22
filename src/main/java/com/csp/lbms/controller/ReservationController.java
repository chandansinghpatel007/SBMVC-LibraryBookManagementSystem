package com.csp.lbms.controller;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.Book;
import com.csp.lbms.entity.Reservation;
import com.csp.lbms.entity.Reservation.ReservationStatus;
import com.csp.lbms.entity.User;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.ReservationRepository;
import com.csp.lbms.repository.UserRepository;
import com.csp.lbms.service.AuditService;

@Controller
public class ReservationController {

	private final ReservationRepository reservationRepo;
	private final BookRepository bookRepo;
	private final UserRepository userRepo;
	private final AuditService auditService;

	ReservationController(ReservationRepository reservationRepo, BookRepository bookRepo, UserRepository userRepo, AuditService auditService) {
		this.reservationRepo = reservationRepo;
		this.bookRepo = bookRepo;
		this.userRepo = userRepo;
		this.auditService = auditService;
	}

	// ── USER: Reserve a book ──────────────────────────────────

	@PostMapping("/reserveBook/{bookId}")
	public String reserveBook(@PathVariable Long bookId, Authentication auth, RedirectAttributes ra) {

		Book book = bookRepo.findById(bookId).orElseThrow();
		User user = userRepo.findByUsername(auth.getName());

		if (book.getAvailability()) {
			ra.addFlashAttribute("flashMessage", "Book is available — visit the counter to issue it directly.");
			return "redirect:/";
		}

		boolean alreadyReserved = reservationRepo.existsByBookAndUserAndStatusIn(book, user,
				List.of(ReservationStatus.PENDING, ReservationStatus.READY));

		if (alreadyReserved) {
			ra.addFlashAttribute("flashError", "You already have an active reservation for this book.");
			return "redirect:/";
		}

		Reservation reservation = new Reservation();
		reservation.setBook(book);
		reservation.setUser(user);
		reservation.setReservedAt(LocalDateTime.now());
		reservation.setStatus(ReservationStatus.PENDING);
		reservationRepo.save(reservation);

		auditService.info(auth.getName(), "BOOK_RESERVED", "Reserved '" + book.getTitle() + "' by " + auth.getName());

		ra.addFlashAttribute("flashMessage", "Reserved! You'll be notified when the book is available.");
		return "redirect:/myBooks";
	}

	// ── USER: Cancel a reservation ────────────────────────────

	@PostMapping("/cancelReservation/{id}")
	public String cancelReservation(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {

		Reservation res = reservationRepo.findById(id).orElseThrow();

		// Security: only the owner can cancel
		if (!res.getUser().getUsername().equals(auth.getName())) {
			ra.addFlashAttribute("flashError", "Unauthorized action.");
			return "redirect:/myBooks";
		}

		// ✅ FIXED: capture status BEFORE changing it
		ReservationStatus previousStatus = res.getStatus();
		res.setStatus(ReservationStatus.CANCELLED);
		reservationRepo.save(res);

		// ✅ FIXED: if reservation was READY, the book was held — free it now
		if (previousStatus == ReservationStatus.READY) {
			Book book = res.getBook();
			book.setAvailability(true);
			bookRepo.save(book);
		}

		auditService.info(auth.getName(), "RESERVATION_CANCELLED",
				auth.getName() + " cancelled reservation for '" + res.getBook().getTitle() + "'");

		ra.addFlashAttribute("flashMessage", "Reservation cancelled successfully.");
		return "redirect:/myBooks";
	}
}