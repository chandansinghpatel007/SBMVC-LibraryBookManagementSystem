package com.csp.lbms.repository;

import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.csp.lbms.entity.Book;

public interface BookRepository extends JpaRepository<Book, Long> {

	Page<Book> findByTitleContainingIgnoreCaseOrAuthorContainingIgnoreCase(String title, String author,
			Pageable pageable);

	Page<Book> findByGenreContainingIgnoreCase(String genre, Pageable pageable);

	Page<Book> findByGenreContainingIgnoreCaseAndAvailability(String genre, Boolean availability, Pageable pageable);

	long countByAvailability(Boolean availability);

	java.util.List<com.csp.lbms.entity.Book> findByAvailabilityTrue();

	@Query("SELECT b.genre, COUNT(b) FROM Book b GROUP BY b.genre")
	List<Object[]> countByGenre();
}