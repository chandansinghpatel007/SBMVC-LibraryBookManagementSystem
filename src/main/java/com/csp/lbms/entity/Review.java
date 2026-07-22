package com.csp.lbms.entity;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "reviews", uniqueConstraints = @UniqueConstraint(columnNames = { "book_id", "user_id" }))
public class Review {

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

	@Min(1)
	@Max(5)
	private Integer rating;

	@Size(max = 500)
	private String comment;

	private LocalDateTime reviewedAt;
}