package com.csp.lbms.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "audit_logs")
public class AuditLog {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String performedBy;
    private String action;

    @Column(length = 500)
    private String description;

    private LocalDateTime timestamp;

    @Enumerated(EnumType.STRING)
    private LogLevel level;

    public enum LogLevel { INFO, WARNING, CRITICAL }
}