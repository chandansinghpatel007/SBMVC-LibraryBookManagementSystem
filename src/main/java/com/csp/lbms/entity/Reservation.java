package com.csp.lbms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "reservations")
public class Reservation {

	@Id
	@GeneratedValue(strategy = GenerationType.IDENTITY)
	private Long id;

	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	@ManyToOne
	@JoinColumn(name = "book_id", nullable = false)
	private Book book;

	@ToString.Exclude
	@EqualsAndHashCode.Exclude
	@ManyToOne
	@JoinColumn(name = "user_id", nullable = false)
	private User user;

	private LocalDateTime reservedAt;
	private LocalDateTime expiresAt;

	@Enumerated(EnumType.STRING)
	private ReservationStatus status;

	public enum ReservationStatus {
		PENDING, READY, FULFILLED, CANCELLED, EXPIRED
	}
}