package com.csp.lbms.repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.csp.lbms.entity.Book;
import com.csp.lbms.entity.Reservation;
import com.csp.lbms.entity.Reservation.ReservationStatus;
import com.csp.lbms.entity.User;

public interface ReservationRepository extends JpaRepository<Reservation, Long> {
	List<Reservation> findByUser(User user);

	List<Reservation> findByBookAndStatus(Book book, ReservationStatus status);

	Optional<Reservation> findFirstByBookAndStatusOrderByReservedAtAsc(Book book, ReservationStatus status);

	boolean existsByBookAndUserAndStatusIn(Book book, User user, List<ReservationStatus> statuses);

	List<Reservation> findByStatusAndExpiresAtBefore(ReservationStatus status, LocalDateTime now);

	long countByStatus(ReservationStatus status);

	boolean existsByBook(Book book);

	boolean existsByUser(User user);
}