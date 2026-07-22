package com.csp.lbms.repository;

import com.csp.lbms.entity.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface ReviewRepository extends JpaRepository<Review, Long> {
	List<Review> findByBook(Book book);

	boolean existsByBookAndUser(Book book, User user);
}