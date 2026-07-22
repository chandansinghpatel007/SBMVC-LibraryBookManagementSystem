package com.csp.lbms.controller;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.csp.lbms.repository.BookRepository;
import com.csp.lbms.repository.IssueRecordRepository;

@RestController
@RequestMapping("/api/charts")
public class ChartDataController {

	private final BookRepository bookRepo;
	private final IssueRecordRepository issueRepo;

	ChartDataController(BookRepository bookRepo, IssueRecordRepository issueRepo) {
		this.bookRepo = bookRepo;
		this.issueRepo = issueRepo;
	}

	@GetMapping("/genreDistribution")
	public Map<String, Object> genreDistribution() {
		List<Object[]> raw = bookRepo.countByGenre();
		List<String> labels = new ArrayList<>();
		List<Long> data = new ArrayList<>();
		raw.forEach(row -> {
			labels.add((String) row[0]);
			data.add((Long) row[1]);
		});
		return Map.of("labels", labels, "data", data);
	}

	@GetMapping("/issuesPerMonth")
	public Map<String, Object> issuesPerMonth() {
		List<Object[]> raw = issueRepo.countIssuesPerMonth();
		List<String> labels = new ArrayList<>();
		List<Long> data = new ArrayList<>();
		raw.forEach(row -> {
			labels.add(row[0].toString()); // month label e.g. "Jan 2025"
			data.add(((Number) row[1]).longValue()); // count
			// row[2] = sort_date (used only for ORDER BY in SQL, ignored here)
		});
		return Map.of("labels", labels, "data", data);
	}

	@GetMapping("/bookAvailability")
	public Map<String, Object> bookAvailability() {
		long available = bookRepo.countByAvailability(true);
		long issued = bookRepo.countByAvailability(false);
		return Map.of("labels", List.of("Available", "Issued"), "data", List.of(available, issued));
	}
}