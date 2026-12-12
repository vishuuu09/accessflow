
package com.accessflow.repository;

import com.accessflow.model.AuditLog;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Repository
public interface AuditLogRepository extends JpaRepository<AuditLog, Long> {

    // Existing methods retained for backward compatibility.
    List<AuditLog> findByActorUserId(Long actorUserId);

    List<AuditLog> findByEntityType(String entityType);

    // Paginated alternatives.
    Page<AuditLog> findByActorUserId(Long actorUserId, Pageable pageable);

    Page<AuditLog> findByEntityType(String entityType, Pageable pageable);

    Page<AuditLog> findAll(Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AuditLog> findByTimeRange(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query(
        value = "SELECT al FROM AuditLog al WHERE al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC",
        countQuery = "SELECT COUNT(al) FROM AuditLog al WHERE al.timestamp BETWEEN :startTime AND :endTime"
    )
    Page<AuditLog> findByTimeRange(
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.actorUserId = :actorUserId AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AuditLog> findByActorAndTimeRange(
            @Param("actorUserId") Long actorUserId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime);

    @Query(
        value = "SELECT al FROM AuditLog al WHERE al.actorUserId = :actorUserId AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC",
        countQuery = "SELECT COUNT(al) FROM AuditLog al WHERE al.actorUserId = :actorUserId AND al.timestamp BETWEEN :startTime AND :endTime"
    )
    Page<AuditLog> findByActorAndTimeRange(
            @Param("actorUserId") Long actorUserId,
            @Param("startTime") LocalDateTime startTime,
            @Param("endTime") LocalDateTime endTime,
            Pageable pageable);

    @Query("SELECT al FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId ORDER BY al.timestamp DESC")
    List<AuditLog> findByEntity(
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId);

    @Query(
        value = "SELECT al FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId ORDER BY al.timestamp DESC",
        countQuery = "SELECT COUNT(al) FROM AuditLog al WHERE al.entityType = :entityType AND al.entityId = :entityId"
    )
    Page<AuditLog> findByEntity(
            @Param("entityType") String entityType,
            @Param("entityId") Long entityId,
            Pageable pageable);
}
