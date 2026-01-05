package com.sanam.roombookingsystem.repository;

import com.sanam.roombookingsystem.entity.AuditLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    @Query("SELECT a FROM AuditLog a ORDER BY a.timestamp DESC")
    List<AuditLog> findAllOrderedByTimestampDesc();

    /**
     * Find all audit logs for a specific target entity and ID
     * Used in booking timeline to show admin actions on that booking
     */
    @Query("SELECT a FROM AuditLog a " +
            "WHERE a.targetEntity = :targetEntity " +
            "AND a.targetId = :targetId " +
            "ORDER BY a.timestamp DESC")
    List<AuditLog> findByTargetEntityAndTargetId(
            @Param("targetEntity") String targetEntity,
            @Param("targetId") Long targetId);
}