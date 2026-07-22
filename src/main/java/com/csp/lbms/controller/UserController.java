package com.csp.lbms.controller;

import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.User;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReservationRepository;
import com.csp.lbms.repository.UserRepository;
import com.csp.lbms.service.AuditService;

@Controller
public class UserController {

	private final UserRepository userRepository;
	private final BCryptPasswordEncoder passwordEncoder;
	private final AuditService auditService;
	private final IssueRecordRepository issueRecordRepository;
	private final ReservationRepository reservationRepository;

	UserController(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder, AuditService auditService,
			IssueRecordRepository issueRecordRepository, ReservationRepository reservationRepository) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditService = auditService;
		this.issueRecordRepository = issueRecordRepository;
		this.reservationRepository = reservationRepository;
	}

	@GetMapping("/profile")
	public String viewProfile(Model model, Authentication auth) {
		model.addAttribute("user", userRepository.findByUsername(auth.getName()));
		return "profile";
	}

	@PostMapping("/changePassword")
	public String changePassword(@RequestParam String currentPassword, @RequestParam String newPassword,
			@RequestParam String confirmNewPassword, Authentication auth, RedirectAttributes ra) {
		User user = userRepository.findByUsername(auth.getName());

		if (!passwordEncoder.matches(currentPassword, user.getPassword())) {
			ra.addFlashAttribute("error", "Current password is incorrect");
			return "redirect:/profile";
		}
		if (!newPassword.equals(confirmNewPassword)) {
			ra.addFlashAttribute("error", "New passwords do not match");
			return "redirect:/profile";
		}
		if (newPassword.length() < 6) {
			ra.addFlashAttribute("error", "Password must be at least 6 characters");
			return "redirect:/profile";
		}

		user.setPassword(passwordEncoder.encode(newPassword));
		userRepository.save(user);
		auditService.info(auth.getName(), "PASSWORD_CHANGED", "User changed their password");
		ra.addFlashAttribute("success", "Password changed successfully!");
		return "redirect:/profile";
	}

	@GetMapping("/admin/users")
	public String manageUsers(Model model) {
		model.addAttribute("users", userRepository.findAll());
		return "admin-users";
	}

	@PostMapping("/admin/users/changeRole/{id}")
	public String changeRole(@PathVariable Long id, @RequestParam String role, Authentication auth,
			RedirectAttributes ra) {
		if (!role.equals("ROLE_USER") && !role.equals("ROLE_ADMIN")) {
			ra.addFlashAttribute("flashError", "Invalid role value.");
			return "redirect:/admin/users";
		}
		User user = userRepository.findById(id).orElseThrow();
		user.setRole(role);
		userRepository.save(user);
		auditService.warning(auth.getName(), "ROLE_CHANGED", user.getUsername() + " role changed to " + role);
		ra.addFlashAttribute("flashMessage", user.getUsername() + " role updated to " + role);
		return "redirect:/admin/users";
	}

	@PostMapping("/admin/users/delete/{id}")
	public String deleteUser(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
		User user = userRepository.findById(id).orElseThrow();

		if (user.getUsername().equals(auth.getName())) {
			ra.addFlashAttribute("flashError", "You cannot delete your own account!");
			return "redirect:/admin/users";
		}

		boolean hasAnyIssueHistory = issueRecordRepository.existsByUser(user);
		boolean hasAnyReservationHistory = reservationRepository.existsByUser(user);

		if (hasAnyIssueHistory || hasAnyReservationHistory) {
			ra.addFlashAttribute("flashError",
					"Cannot delete '" + user.getUsername() + "' — they have issue or "
							+ "reservation history. User accounts with circulation records "
							+ "cannot be deleted to preserve audit history.");
			return "redirect:/admin/users";
		}

		auditService.critical(auth.getName(), "USER_DELETED", "Deleted user: " + user.getUsername());
		userRepository.deleteById(id);
		ra.addFlashAttribute("flashMessage", "User deleted.");
		return "redirect:/admin/users";
	}
}