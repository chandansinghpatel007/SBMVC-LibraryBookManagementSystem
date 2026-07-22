package com.csp.lbms.controller;

import java.time.LocalDateTime;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.Book;
import com.csp.lbms.entity.IssueRecord.IssueStatus;
import com.csp.lbms.entity.Review;
import com.csp.lbms.entity.User;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReviewRepository;
import com.csp.lbms.repository.UserRepository;

@Controller
public class ReviewController {

	private final ReviewRepository reviewRepo;
	private final BookRepository bookRepo;
	private final UserRepository userRepo;
	private final IssueRecordRepository issueRepo;

	ReviewController(ReviewRepository reviewRepo, BookRepository bookRepo, UserRepository userRepo,
			IssueRecordRepository issueRepo) {
		this.reviewRepo = reviewRepo;
		this.bookRepo = bookRepo;
		this.userRepo = userRepo;
		this.issueRepo = issueRepo;
	}

	@PostMapping("/review/{bookId}")
	public String submitReview(@PathVariable Long bookId, @RequestParam(defaultValue = "0") Integer rating,
			@RequestParam(required = false) String comment, Authentication auth, RedirectAttributes ra) {

		Book book = bookRepo.findById(bookId).orElseThrow();
		User user = userRepo.findByUsername(auth.getName());

		// Only users who have returned the book can review
		boolean hasBorrowed = issueRepo.existsByBookAndUserAndStatus(book, user, IssueStatus.RETURNED);

		if (!hasBorrowed) {
			ra.addFlashAttribute("flashError", "You can only review books you have borrowed and returned.");
			return "redirect:/myBooks";
		}

		if (reviewRepo.existsByBookAndUser(book, user)) {
			ra.addFlashAttribute("flashError", "You have already reviewed this book.");
			return "redirect:/myBooks";
		}

		if (rating < 1 || rating > 5) {
			ra.addFlashAttribute("flashError", "Rating must be between 1 and 5.");
			return "redirect:/myBooks";
		}

		Review review = new Review();
		review.setBook(book);
		review.setUser(user);
		review.setRating(rating);
		review.setComment(comment);
		review.setReviewedAt(LocalDateTime.now());
		reviewRepo.save(review);

		ra.addFlashAttribute("flashMessage", "Review submitted. Thank you!");
		return "redirect:/myBooks";
	}
}