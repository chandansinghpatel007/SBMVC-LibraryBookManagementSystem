package com.csp.lbms.controller;

import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import com.csp.lbms.dto.RegisterDto;
import com.csp.lbms.entity.User;
import com.csp.lbms.repository.UserRepository;
import com.csp.lbms.service.AuditService;
import com.csp.lbms.service.EmailService;

import jakarta.validation.Valid;

@Controller
public class AuthController {

	private final UserRepository userRepository;
	private final BCryptPasswordEncoder passwordEncoder;
	private final AuditService auditService;
	private final EmailService emailService;

	AuthController(UserRepository userRepository, BCryptPasswordEncoder passwordEncoder, AuditService auditService,
			EmailService emailService) {
		this.userRepository = userRepository;
		this.passwordEncoder = passwordEncoder;
		this.auditService = auditService;
		this.emailService = emailService;
	}

	@GetMapping("/login")
	public String loginPage() {
		return "login";
	}

	@GetMapping("/register")
	public String showRegisterPage(Model model) {
		model.addAttribute("user", new RegisterDto());
		return "register";
	}

	@PostMapping("/register")
	public String registerUser(@Valid @ModelAttribute("user") RegisterDto dto, BindingResult result, Model model) {
		if (result.hasErrors())
			return "register";

		if (!dto.getPassword().equals(dto.getConfirmPassword())) {
			model.addAttribute("error", "Passwords do not match");
			return "register";
		}
		if (userRepository.existsByUsername(dto.getUsername())) {
			model.addAttribute("error", "Username already exists");
			return "register";
		}

		// ✅ Server-side role whitelist — never trust client-submitted roles
		String role = dto.getRole();
		if (role == null || (!role.equals("ROLE_USER") && !role.equals("ROLE_ADMIN"))) {
			model.addAttribute("error", "Invalid role selected");
			return "register";
		}

		User user = new User();
		user.setUsername(dto.getUsername());
		user.setPassword(passwordEncoder.encode(dto.getPassword()));
		user.setRole(role);
		user.setEmail(dto.getEmail());
		userRepository.save(user);

		auditService.info(dto.getUsername(), "USER_REGISTERED", "New user registered with role: " + dto.getRole());

		if (dto.getEmail() != null && !dto.getEmail().isEmpty()) {
			emailService.sendWelcomeEmail(dto.getEmail(), dto.getUsername());
		}

		model.addAttribute("success", "Registration successful! Please login.");
		return "login";
	}
}