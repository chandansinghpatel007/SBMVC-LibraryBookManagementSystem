package com.csp.lbms.service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

import org.springframework.stereotype.Service;

import com.csp.lbms.entity.IssueRecord;
import com.csp.lbms.entity.IssueRecord.IssueStatus;

@Service
public class FineService {

	// ₹5 per overdue day
	private static final BigDecimal FINE_PER_DAY = new BigDecimal("5.00");

	public BigDecimal calculateFine(IssueRecord issue) {
		if (issue == null || issue.getDueDate() == null) {
			return BigDecimal.ZERO;
		}

		IssueStatus status = issue.getStatus();
		if (status == null)
			return BigDecimal.ZERO;

		if (status == IssueStatus.RETURNED && issue.getReturnDate() != null) {
			long days = ChronoUnit.DAYS.between(issue.getDueDate(), issue.getReturnDate());
			return days > 0 ? FINE_PER_DAY.multiply(BigDecimal.valueOf(days)) : BigDecimal.ZERO;
		}

		if (status == IssueStatus.ISSUED || status == IssueStatus.OVERDUE) {
			long days = ChronoUnit.DAYS.between(issue.getDueDate(), LocalDate.now());
			return days > 0 ? FINE_PER_DAY.multiply(BigDecimal.valueOf(days)) : BigDecimal.ZERO;
		}

		return BigDecimal.ZERO;
	}
}