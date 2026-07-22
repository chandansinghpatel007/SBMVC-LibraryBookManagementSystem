package com.csp.lbms.repository;

import com.csp.lbms.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
	User findByUsername(String username);

	boolean existsByUsername(String username);

	long countByRole(String role);
}