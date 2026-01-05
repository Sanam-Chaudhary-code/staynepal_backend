package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.entity.AuditLog;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminAuditLogResponse {

    private Long id;
    private String adminName;
    private String actionType;
    private String targetEntity;
    private Long targetId;
    private String details;
    private LocalDateTime timestamp;

    public static AdminAuditLogResponse from(AuditLog log) {
        return AdminAuditLogResponse.builder()
                .id(log.getId())
                .adminName(log.getAdmin().getFullName())
                .actionType(log.getActionType())
                .targetEntity(log.getTargetEntity())
                .targetId(log.getTargetId())
                .details(log.getDetails())
                .timestamp(log.getTimestamp())
                .build();
    }
}