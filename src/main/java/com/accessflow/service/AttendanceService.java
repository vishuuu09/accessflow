package com.accessflow.service;

import com.accessflow.dto.AttendanceReportResponse;
import com.accessflow.dto.AttendanceSummaryResponse;
import com.accessflow.model.AccessLog;
import com.accessflow.model.NfcCard;
import com.accessflow.model.User;
import com.accessflow.repository.AccessLogRepository;
import com.accessflow.repository.NfcCardRepository;
import com.accessflow.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class AttendanceService {

    private final AccessLogRepository accessLogRepository;
    private final UserRepository userRepository;
    private final NfcCardRepository nfcCardRepository;

    @Transactional(readOnly = true)
    public List<AttendanceReportResponse> getDailyAttendanceReport(LocalDate date) {
        LocalDateTime startOfDay = date.atStartOfDay();
        LocalDateTime endOfDay = date.atTime(LocalTime.MAX);

        List<AccessLog> logs = accessLogRepository.findByTimeRange(startOfDay, endOfDay);

        // Group by user
        Map<Long, List<AccessLog>> logsByUser = logs.stream()
                .filter(log -> log.getUser() != null && log.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.groupingBy(log -> log.getUser().getId()));

        List<AttendanceReportResponse> reports = new ArrayList<>();
        for (Map.Entry<Long, List<AccessLog>> entry : logsByUser.entrySet()) {
            List<AccessLog> userLogs = entry.getValue();
            User user = userLogs.get(0).getUser();

            // Sort by timestamp
            userLogs.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));

            LocalDateTime firstEntry = userLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY)
                    .map(AccessLog::getTimestamp)
                    .findFirst()
                    .orElse(null);

            LocalDateTime lastExit = userLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT)
                    .map(AccessLog::getTimestamp)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            AttendanceReportResponse report = AttendanceReportResponse.builder()
                    .userId(user.getId())
                    .userEmail(user.getEmail())
                    .userFullName(user.getFullName())
                    .date(date)
                    .firstEntry(firstEntry)
                    .lastExit(lastExit)
                    .totalEntries((int) userLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count())
                    .totalExits((int) userLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count())
                    .status(determineAttendanceStatus(firstEntry, lastExit))
                    .build();
            reports.add(report);
        }

        return reports;
    }

    @Transactional(readOnly = true)
    public AttendanceSummaryResponse getAttendanceSummary(LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        List<AccessLog> logs = accessLogRepository.findByTimeRange(start, end);
        List<AccessLog> grantedLogs = logs.stream()
                .filter(l -> l.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.toList());

        long totalEntries = grantedLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count();
        long totalExits = grantedLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count();
        long uniqueUsers = grantedLogs.stream()
                .filter(l -> l.getUser() != null)
                .map(l -> l.getUser().getId())
                .distinct()
                .count();
        long deniedAccess = logs.stream().filter(l -> l.getStatus() == AccessLog.AccessStatus.DENIED).count();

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
    public List<AttendanceReportResponse> getUserAttendanceReport(Long userId, LocalDate startDate, LocalDate endDate) {
        LocalDateTime start = startDate.atStartOfDay();
        LocalDateTime end = endDate.atTime(LocalTime.MAX);

        List<AccessLog> logs = accessLogRepository.findByUserIdAndTimeRange(userId, start, end);
        List<AccessLog> grantedLogs = logs.stream()
                .filter(l -> l.getStatus() == AccessLog.AccessStatus.GRANTED)
                .collect(Collectors.toList());

        // Group by date
        Map<LocalDate, List<AccessLog>> logsByDate = grantedLogs.stream()
                .collect(Collectors.groupingBy(l -> l.getTimestamp().toLocalDate()));

        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            return List.of();
        }

        List<AttendanceReportResponse> reports = new ArrayList<>();
        for (Map.Entry<LocalDate, List<AccessLog>> entry : logsByDate.entrySet()) {
            List<AccessLog> dayLogs = entry.getValue();
            dayLogs.sort((a, b) -> a.getTimestamp().compareTo(b.getTimestamp()));

            LocalDateTime firstEntry = dayLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY)
                    .map(AccessLog::getTimestamp)
                    .findFirst()
                    .orElse(null);

            LocalDateTime lastExit = dayLogs.stream()
                    .filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT)
                    .map(AccessLog::getTimestamp)
                    .max(LocalDateTime::compareTo)
                    .orElse(null);

            AttendanceReportResponse report = AttendanceReportResponse.builder()
                    .userId(user.getId())
                    .userEmail(user.getEmail())
                    .userFullName(user.getFullName())
                    .date(entry.getKey())
                    .firstEntry(firstEntry)
                    .lastExit(lastExit)
                    .totalEntries((int) dayLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.ENTRY).count())
                    .totalExits((int) dayLogs.stream().filter(l -> l.getAccessType() == AccessLog.AccessType.EXIT).count())
                    .status(determineAttendanceStatus(firstEntry, lastExit))
                    .build();
            reports.add(report);
        }

        return reports;
    }

    private String determineAttendanceStatus(LocalDateTime firstEntry, LocalDateTime lastExit) {
        if (firstEntry == null) {
            return "ABSENT";
        }
        if (lastExit == null) {
            return "IN_CAMPUS";
        }
        return "PRESENT";
    }
}
