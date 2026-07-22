package com.csp.lbms.service;

import com.csp.lbms.entity.Book;
import org.springframework.data.domain.Page;
import java.util.List;

public interface BookService {
	Page<Book> getAllBooks(int page, String sortField, String sortDir, String keyword, String genre);

	void saveBook(Book book);

	Book getBookById(Long id);

	void deleteBook(Long id);

	long totalBooks();

	long availableBooks();

	long issuedBooks();

	List<Book> getAllBooksForExport();

	boolean canDeleteBook(Long id);

	void saveAll(java.util.List<Book> books);
}