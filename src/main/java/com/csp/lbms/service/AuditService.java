package com.csp.lbms.service;

import java.time.LocalDateTime;

import org.springframework.stereotype.Service;

import com.csp.lbms.entity.AuditLog;
import com.csp.lbms.entity.AuditLog.LogLevel;
import com.csp.lbms.repository.AuditLogRepository;

@Service
public class AuditService {

	private final AuditLogRepository auditLogRepository;

	AuditService(AuditLogRepository auditLogRepository) {
		this.auditLogRepository = auditLogRepository;
	}

	public void log(String performedBy, String action, String description, LogLevel level) {
		AuditLog log = new AuditLog();
		log.setPerformedBy(performedBy);
		log.setAction(action);
		log.setDescription(description);
		log.setTimestamp(LocalDateTime.now());
		log.setLevel(level);
		auditLogRepository.save(log);
	}

	public void info(String by, String action, String desc) {
		log(by, action, desc, LogLevel.INFO);
	}

	public void warning(String by, String action, String desc) {
		log(by, action, desc, LogLevel.WARNING);
	}

	public void critical(String by, String action, String desc) {
		log(by, action, desc, LogLevel.CRITICAL);
	}
}