package com.sanam.roombookingsystem.dto.admin;

import com.sanam.roombookingsystem.entity.Report;
import lombok.Builder;
import lombok.Data;
import java.time.LocalDateTime;

@Data
@Builder
public class AdminReportResponse {

    private Long id;
    private String entityType;
    private Long entityId;
    private String reason;
    private Report.ReportStatus status;
    private LocalDateTime createdAt;
    private String reportedByName;

    public static AdminReportResponse from(Report report) {
        return AdminReportResponse.builder()
                .id(report.getId())
                .entityType(report.getEntityType())
                .entityId(report.getEntityId())
                .reason(report.getReason())
                .status(report.getStatus())
                .createdAt(report.getCreatedAt())
                .reportedByName(report.getReportedBy().getFullName())
                .build();
    }
}