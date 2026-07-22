package com.csp.lbms.dto;

import jakarta.validation.constraints.*;
import lombok.*;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class RegisterDto {

	@NotBlank(message = "Username is required")
	@Size(min = 3, max = 30, message = "Username must be 3–30 characters")
	@Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "Username can only contain letters, numbers, underscores")
	private String username;

	@NotBlank(message = "Password is required")
	@Size(min = 6, max = 50, message = "Password must be at least 6 characters")
	private String password;

	@NotBlank(message = "Please confirm your password")
	private String confirmPassword;

	@NotBlank(message = "Please select a role")
	@Pattern(regexp = "ROLE_USER|ROLE_ADMIN", message = "Invalid role selected")
	private String role;

	private String email;
}