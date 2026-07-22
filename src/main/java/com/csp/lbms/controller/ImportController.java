package com.csp.lbms.controller;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.Book;
import com.csp.lbms.service.AuditService;
import com.csp.lbms.service.BookService;

@Controller
public class ImportController {

	private final BookService bookService;
	private final AuditService auditService;

	ImportController(BookService bookService, AuditService auditService) {
		this.bookService = bookService;
		this.auditService = auditService;
	}

	@PostMapping("/admin/importBooks")
	public String importBooks(@RequestParam MultipartFile file, Authentication auth, RedirectAttributes ra) {

		if (file.isEmpty()) {
			ra.addFlashAttribute("flashError", "Please select a CSV file.");
			return "redirect:/";
		}

		String filename = file.getOriginalFilename();
		if (filename == null || !filename.toLowerCase().endsWith(".csv")) {
			ra.addFlashAttribute("flashError", "Only CSV files are supported.");
			return "redirect:/";
		}

		List<Book> books = new ArrayList<>();
		int errorCount = 0;

		try (BufferedReader reader = new BufferedReader(new InputStreamReader(file.getInputStream()))) {

			String line;
			boolean firstLine = true;

			while ((line = reader.readLine()) != null) {
				if (firstLine) {
					firstLine = false;
					continue;
				} // skip header
				if (line.isBlank())
					continue;

				try {
					String[] cols = line.split(",(?=(?:[^\"]*\"[^\"]*\")*[^\"]*$)");
					if (cols.length < 5) {
						errorCount++;
						continue;
					}

					Book book = new Book();
					book.setTitle(cols[0].trim().replace("\"", ""));
					book.setAuthor(cols[1].trim().replace("\"", ""));
					book.setGenre(cols[2].trim().replace("\"", ""));
					book.setPrice(new BigDecimal(cols[3].trim()));
					book.setAvailability(Boolean.parseBoolean(cols[4].trim().replace("\"", "")));
					books.add(book);

				} catch (Exception e) {
					errorCount++;
				}
			}

			bookService.saveAll(books);

			auditService.info(auth.getName(), "BOOKS_IMPORTED", "Imported " + books.size() + " books via CSV.");

		} catch (Exception e) {
			ra.addFlashAttribute("flashError", "Failed to parse CSV: " + e.getMessage());
			return "redirect:/";
		}

		ra.addFlashAttribute("flashMessage", books.size() + " books imported successfully!"
				+ (errorCount > 0 ? " (" + errorCount + " rows skipped due to errors)" : ""));
		return "redirect:/";
	}
}