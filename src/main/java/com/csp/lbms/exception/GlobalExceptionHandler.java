package com.csp.lbms.exception;

import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.ControllerAdvice;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@ControllerAdvice
public class GlobalExceptionHandler {

	@ExceptionHandler(BookNotFoundException.class)
	public String handleBookNotFound(BookNotFoundException ex, Model model) {
		model.addAttribute("errorMessage", ex.getMessage());
		return "error";
	}

	@ExceptionHandler(NoResourceFoundException.class)
	public void handle404(HttpServletResponse response) throws Exception {
		response.sendError(HttpStatus.NOT_FOUND.value());
	}

	@ExceptionHandler(Exception.class)
	public String handleGeneral(Exception ex, Model model) {
		model.addAttribute("errorMessage", "Something went wrong. Please try again.");
		return "error";
	}
}