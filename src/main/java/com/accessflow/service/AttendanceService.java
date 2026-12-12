
package com.accessflow.service;

import com.accessflow.config.CampusTimeConfig;
import com.accessflow.dto.AttendanceReportResponse;
import com.accessflow.dto.AttendanceSummaryResponse;
import com.accessflow.model.AccessLog;
import com.accessflow.model.User;
import com.accessflow.repository.AccessLogRepository;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AccessLogRepository accessLogRepository;
    private final UserRepository userRepository;
    private final CampusTimeConfig campusTimeConfig;

    private ZoneId campusZone() {
        return campusTimeConfig.getZoneId();
    }

    private Instant startOfDay(LocalDate date) {
        return date.atStartOfDay(campusZone()).toInstant();
    }

    private Instant startOfNextDay(LocalDate date) {
        return date.plusDays(1).atStartOfDay(campusZone()).toInstant();
    }

    private LocalDateTime toCampusDateTime(Instant timestamp) {
        return timestamp == null ? null :
                timestamp.atZone(campusZone()).toLocalDateTime();
    }

    @Transactional(readOnly = true)
    public List<AttendanceReportResponse> getDailyAttendanceReport(LocalDate date) {
        List<AccessLog> logs = accessLogRepository.findByTimeRangeExclusive(
                startOfDay(date), startOfNextDay(date));

        Map<Long, List<AccessLog>> logsByUser = logs.stream()
                .filter(log -> log.getUser() != null
                        && log.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.groupingBy(log -> log.getUser().getId()));

        List<AttendanceReportResponse> reports = new ArrayList<>();

        for (Map.Entry<Long, List<AccessLog>> entry : logsByUser.entrySet()) {
            List<AccessLog> userLogs = entry.getValue();
            User user = userLogs.get(0).getUser();

            userLogs.sort(Comparator.comparing(AccessLog::getTimestamp));

            Instant firstEntryInstant = userLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY)
                    .map(AccessLog::getTimestamp)
                    .findFirst()
                    .orElse(null);

            Instant lastExitInstant = userLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT)
                    .map(AccessLog::getTimestamp)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            LocalDateTime firstEntry = toCampusDateTime(firstEntryInstant);
            LocalDateTime lastExit = toCampusDateTime(lastExitInstant);

            reports.add(AttendanceReportResponse.builder()
                    .userId(user.getId())
                    .userEmail(user.getEmail())
                    .userFullName(user.getFullName())
                    .date(date)
                    .firstEntry(firstEntry)
                    .lastExit(lastExit)
                    .totalEntries((int) userLogs.stream()
                            .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count())
                    .totalExits((int) userLogs.stream()
                            .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count())
                    .status(determineAttendanceStatus(firstEntry, lastExit))
                    .build());
        }

        return reports;
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getAttendanceSummary(
            LocalDate startDate, LocalDate endDate) {

        List<AccessLog> logs = accessLogRepository.findByTimeRangeExclusive(
                startOfDay(startDate), startOfNextDay(endDate));

        List<AccessLog> grantedLogs = logs.stream()
                .filter(l -> l.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.toList());

        long totalEntries = grantedLogs.stream()
                .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count();

        long totalExits = grantedLogs.stream()
                .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count();

        long uniqueUsers = grantedLogs.stream()
                .filter(l -> l.getUser() != null)
                .map(l -> l.getUser().getId())
                .distinct()
                .count();

        long deniedAccess = logs.stream()
                .filter(l -> l.getStatus() == AccessLog.AccessStatus.DENIED).count();

        return AttendanceSummaryResponse.builder()
                .startDate(startDate)
                .endDate(endDate)
                .totalEntries(totalEntries)
                .totalExits(totalExits)
                .uniqueUsers(uniqueUsers)
                .deniedAccess(deniedAccess)
                .build();
    }

    @Transactional(readOnly = true)
    public List<AttendanceReportResponse> getUserAttendanceReport(
            Long userId, LocalDate startDate, LocalDate endDate) {

        List<AccessLog> logs = accessLogRepository.findByUserIdAndTimeRangeExclusive(
                userId, startOfDay(startDate), startOfNextDay(endDate));

        List<AccessLog> grantedLogs = logs.stream()
                .filter(l -> l.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.toList());

        Map<LocalDate, List<AccessLog>> logsByDate = grantedLogs.stream()
                .collect(Collectors.groupingBy(
                        l -> l.getTimestamp().atZone(campusZone()).toLocalDate()));

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return List.of();
        }

        List<AttendanceReportResponse> reports = new ArrayList<>();

        for (Map.Entry<LocalDate, List<AccessLog>> entry : logsByDate.entrySet()) {
            List<AccessLog> dayLogs = entry.getValue();
            dayLogs.sort(Comparator.comparing(AccessLog::getTimestamp));

            Instant firstEntryInstant = dayLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY)
                    .map(AccessLog::getTimestamp)
                    .findFirst()
                    .orElse(null);

            Instant lastExitInstant = dayLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT)
                    .map(AccessLog::getTimestamp)
                    .max(Comparator.naturalOrder())
                    .orElse(null);

            LocalDateTime firstEntry = toCampusDateTime(firstEntryInstant);
            LocalDateTime lastExit = toCampusDateTime(lastExitInstant);

            reports.add(AttendanceReportResponse.builder()
                    .userId(user.getId())
                    .userEmail(user.getEmail())
                    .userFullName(user.getFullName())
                    .date(entry.getKey())
                    .firstEntry(firstEntry)
                    .lastExit(lastExit)
                    .totalEntries((int) dayLogs.stream()
                            .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count())
                    .totalExits((int) dayLogs.stream()
                            .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count())
                    .status(determineAttendanceStatus(firstEntry, lastExit))
                    .build());
        }

        return reports;
    }

    private String determineAttendanceStatus(
            LocalDateTime firstEntry, LocalDateTime lastExit) {
        if (firstEntry == null) {
            return "ABSENT";
        }
        if (lastExit == null) {
            return "IN_CAMPUS";
        }
        return "PRESENT";
    }
}
