package com.csp.lbms.controller;

import java.io.PrintWriter;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.Page;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.csp.lbms.entity.Book;
import com.csp.lbms.repository.AuditLogRepository;
import com.csp.lbms.service.AuditService;
import com.csp.lbms.service.BookService;

import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
public class BookController {

	private final BookService service;
	private final AuditService auditService;
	private final AuditLogRepository auditLogRepository;

	BookController(BookService service, AuditService auditService, AuditLogRepository auditLogRepository) {
		this.service = service;
		this.auditService = auditService;
		this.auditLogRepository = auditLogRepository;
	}

	@GetMapping("/")
	public String viewHomePage(Model model, @RequestParam(defaultValue = "1") int page,
			@RequestParam(defaultValue = "title") String sortField, @RequestParam(defaultValue = "asc") String sortDir,
			@RequestParam(required = false) String keyword,
			@RequestParam(required = false, defaultValue = "all") String genre, Authentication auth) {

		final java.util.Set<String> ALLOWED_SORT = java.util.Set.of("title", "author", "genre", "price");
		if (!ALLOWED_SORT.contains(sortField))
			sortField = "title";

		Page<Book> bookPage = service.getAllBooks(page, sortField, sortDir, keyword, genre);
		model.addAttribute("bookPage", bookPage);
		model.addAttribute("currentPage", page);
		model.addAttribute("totalPages", bookPage.getTotalPages());
		model.addAttribute("sortField", sortField);
		model.addAttribute("sortDir", sortDir);
		model.addAttribute("reverseSortDir", sortDir.equals("asc") ? "desc" : "asc");
		model.addAttribute("keyword", keyword);
		model.addAttribute("genre", genre);
		model.addAttribute("totalBooks", service.totalBooks());
		model.addAttribute("availableBooks", service.availableBooks());
		model.addAttribute("issuedBooks", service.issuedBooks());

		if (auth != null && auth.getAuthorities().stream().anyMatch(a -> a.getAuthority().equals("ROLE_ADMIN"))) {
			model.addAttribute("recentActivity", auditLogRepository.findTop10ByOrderByTimestampDesc());
		}
		return "index";
	}

	@GetMapping("/showNewBookForm")
	public String showNewBookForm(Model model) {
		model.addAttribute("book", new Book());
		return "add-book";
	}

	@PostMapping("/saveBook")
	public String saveBook(@Valid @ModelAttribute Book book, BindingResult result, Authentication auth,
			RedirectAttributes ra) {
		if (result.hasErrors())
			return book.getId() == null ? "add-book" : "edit-book";

		boolean isUpdate = book.getId() != null;

		if (isUpdate) {
			Book existing = service.getBookById(book.getId());
			existing.setTitle(book.getTitle());
			existing.setAuthor(book.getAuthor());
			existing.setGenre(book.getGenre());
			existing.setPrice(book.getPrice());
			existing.setAvailability(book.getAvailability());
			service.saveBook(existing);
		} else {
			service.saveBook(book);
		}

		auditService.info(auth.getName(), isUpdate ? "BOOK_UPDATED" : "BOOK_ADDED",
				(isUpdate ? "Updated" : "Added") + " book: " + book.getTitle());

		ra.addFlashAttribute("flashMessage", isUpdate ? "Book updated successfully!" : "Book added successfully!");
		return "redirect:/";
	}

	@GetMapping("/showFormForUpdate/{id}")
	public String showFormForUpdate(@PathVariable Long id, Model model) {
		model.addAttribute("book", service.getBookById(id));
		return "edit-book";
	}

	@PostMapping("/deleteBook/{id}")
	public String deleteBook(@PathVariable Long id, Authentication auth, RedirectAttributes ra) {
		Book book = service.getBookById(id);

		if (!service.canDeleteBook(id)) {
			ra.addFlashAttribute("flashError",
					"Cannot delete '" + book.getTitle() + "' — it has issue or "
							+ "reservation history (active or past). Books with circulation "
							+ "records cannot be deleted to preserve audit history.");
			return "redirect:/";
		}

		auditService.warning(auth.getName(), "BOOK_DELETED", "Deleted book: " + book.getTitle() + " (ID: " + id + ")");

		try {
			service.deleteBook(id);
		} catch (DataIntegrityViolationException e) {
			ra.addFlashAttribute("flashError", "Cannot delete '" + book.getTitle() + "' — it now has related "
					+ "records. Please refresh and try again.");
			return "redirect:/";
		}

		ra.addFlashAttribute("flashMessage", "Book deleted successfully.");
		return "redirect:/";
	}

	@GetMapping("/admin/exportBooks")
	public void exportBooks(HttpServletResponse response) throws Exception {
		response.setContentType("text/csv; charset=UTF-8");
		response.setHeader("Content-Disposition", "attachment; filename=\"books.csv\"");
		PrintWriter writer = response.getWriter();
		writer.println("ID,Title,Author,Genre,Price,Availability");
		for (Book b : service.getAllBooksForExport()) {
			writer.printf("%d,%s,%s,%s,%.2f,%s%n", b.getId(), csvEscape(b.getTitle()), csvEscape(b.getAuthor()),
					csvEscape(b.getGenre()), b.getPrice(), b.getAvailability() ? "Available" : "Issued");
		}
		writer.flush();
	}

	private String csvEscape(String value) {
		if (value == null)
			return "\"\"";
		if (value.matches("^[=+\\-@\\t\\r].*"))
			value = "'" + value;
		value = value.replace("\"", "\"\"");
		return "\"" + value + "\"";
	}
}