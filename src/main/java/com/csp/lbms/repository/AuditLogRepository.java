package com.csp.lbms.repository;

import com.csp.lbms.entity.AuditLog;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {
	List<AuditLog> findTop10ByOrderByTimestampDesc();

	Page<AuditLog> findAllByOrderByTimestampDesc(Pageable pageable);
}