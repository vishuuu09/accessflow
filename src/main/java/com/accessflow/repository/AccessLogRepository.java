package com.accessflow.repository;

import com.accessflow.model.AccessLog;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Repository
public interface AccessLogRepository extends JpaRepository<AccessLog, Long> {

    Optional<AccessLog> findByCardUidAndStatus(String cardUid, AccessLog.AccessStatus status);

    List<AccessLog> findByCardUid(String cardUid);

    List<AccessLog> findByUserId(Long userId);

    List<AccessLog> findByGateId(String gateId);

    @Query("SELECT al FROM AccessLog al WHERE al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByTimeRange(@Param("startTime") Instant startTime, @Param("endTime") Instant endTime);


    @Query("SELECT al FROM AccessLog al WHERE al.timestamp >= :startTime AND al.timestamp < :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByTimeRangeExclusive(@Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    @Query("SELECT al FROM AccessLog al WHERE al.user.id = :userId AND al.timestamp >= :startTime AND al.timestamp < :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByUserIdAndTimeRangeExclusive(@Param("userId") Long userId, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);
    @Query("SELECT al FROM AccessLog al WHERE al.gateId = :gateId AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByGateAndTimeRange(@Param("gateId") String gateId, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    @Query("SELECT al FROM AccessLog al WHERE al.cardUid = :cardUid AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByCardUidAndTimeRange(@Param("cardUid") String cardUid, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    @Query("SELECT al FROM AccessLog al WHERE al.user.id = :userId AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByUserIdAndTimeRange(@Param("userId") Long userId, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);

    @Query("SELECT al FROM AccessLog al WHERE al.status = :status AND al.timestamp BETWEEN :startTime AND :endTime ORDER BY al.timestamp DESC")
    List<AccessLog> findByStatusAndTimeRange(@Param("status") AccessLog.AccessStatus status, @Param("startTime") Instant startTime, @Param("endTime") Instant endTime);
}
