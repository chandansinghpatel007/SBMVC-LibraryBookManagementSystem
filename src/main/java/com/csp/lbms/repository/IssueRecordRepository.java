package com.csp.lbms.repository;

import java.time.LocalDate;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import com.csp.lbms.entity.Book;
import com.csp.lbms.entity.IssueRecord;
import com.csp.lbms.entity.IssueRecord.IssueStatus;
import com.csp.lbms.entity.User;

public interface IssueRecordRepository extends JpaRepository<IssueRecord, Long> {
	List<IssueRecord> findByUser(User user);

	List<IssueRecord> findByStatus(IssueStatus status);

	List<IssueRecord> findByDueDateBeforeAndStatus(LocalDate date, IssueStatus status);

	boolean existsByBookAndUserAndStatus(Book book, User user, IssueStatus status);

	boolean existsByBookIdAndStatus(Long bookId, IssueStatus status);

	boolean existsByBookId(Long bookId);

	boolean existsByUser(com.csp.lbms.entity.User user);

	long countByStatus(IssueStatus status);

	@Query(value = "SELECT DATE_FORMAT(issue_date, '%b %Y') as month, COUNT(*) as cnt, "
			+ "MIN(issue_date) as sort_date " + "FROM issue_records "
			+ "WHERE issue_date >= DATE_SUB(CURDATE(), INTERVAL 6 MONTH) "
			+ "GROUP BY DATE_FORMAT(issue_date, '%b %Y') " + "ORDER BY sort_date ASC", nativeQuery = true)
	List<Object[]> countIssuesPerMonth();
}