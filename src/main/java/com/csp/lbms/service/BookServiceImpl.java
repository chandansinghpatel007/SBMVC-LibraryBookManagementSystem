package com.csp.lbms.service;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;

import com.csp.lbms.entity.Book;
import com.csp.lbms.exception.BookNotFoundException;
import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;
import com.csp.lbms.repository.ReservationRepository;

@Service
public class BookServiceImpl implements BookService {

	private final BookRepository repository;

	private final IssueRecordRepository issueRecordRepository;

	private final ReservationRepository reservationRepository;

	BookServiceImpl(BookRepository repository, IssueRecordRepository issueRecordRepository,
			ReservationRepository reservationRepository) {
		this.repository = repository;
		this.issueRecordRepository = issueRecordRepository;
		this.reservationRepository = reservationRepository;
	}

	@Override
	public Page<Book> getAllBooks(int page, String sortField, String sortDir, String keyword, String genre) {
		if (sortDir == null || (!sortDir.equalsIgnoreCase("asc") && !sortDir.equalsIgnoreCase("desc"))) {
			sortDir = "asc";
		}
		Sort sort = sortDir.equalsIgnoreCase("asc") ? Sort.by(sortField).ascending() : Sort.by(sortField).descending();
		Pageable pageable = PageRequest.of(page - 1, 5, sort);

		if (keyword != null && !keyword.isEmpty()) {
			return repository.findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(keyword, keyword, pageable);
		}
		if (genre != null && !genre.isEmpty() && !genre.equalsIgnoreCase("all")) {
			return repository.findByGenreContainingIgnoreCase(genre, pageable);
		}
		return repository.findAll(pageable);
	}

	@Override
	public void saveBook(Book book) {
		repository.save(book);
	}

	@Override
	public void saveAll(List<Book> books) {
		repository.saveAll(books);
	}

	@Override
	public Book getBookById(Long id) {
		return repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
	}

	@Override
	public void deleteBook(Long id) {
		repository.deleteById(id);
	}

	@Override
	public long totalBooks() {
		return repository.count();
	}

	@Override
	public long availableBooks() {
		return repository.countByAvailability(true);
	}

	@Override
	public long issuedBooks() {
		return repository.countByAvailability(false);
	}

	@Override
	public List<Book> getAllBooksForExport() {
		return repository.findAll(Sort.by("title").ascending());
	}

	@Override
	public boolean canDeleteBook(Long id) {
		Book book = repository.findById(id).orElseThrow(() -> new BookNotFoundException(id));

		if (issueRecordRepository.existsByBookId(id))
			return false;

		boolean hasAnyReservationHistory = reservationRepository.existsByBook(book);

		return !hasAnyReservationHistory;
	}
}