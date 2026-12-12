
package com.accessflow.service;

import com.accessflow.config.CampusTimeConfig;
import com.accessflow.dto.AttendanceReportResponse;
import com.accessflow.model.AccessLog;
import com.accessflow.model.Role;
import com.accessflow.model.User;
import com.accessflow.repository.AccessLogRepository;
import com.accessflow.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AttendanceServiceTest {

    @Mock
    private AccessLogRepository accessLogRepository;

    @Mock
    private UserRepository userRepository;

    private CampusTimeConfig campusTimeConfig;

    private AttendanceService attendanceService;

    private User testUser;

    @BeforeEach
    void setUp() {
        campusTimeConfig = new CampusTimeConfig();
        campusTimeConfig.setTimeZone("Asia/Kolkata");

        attendanceService = new AttendanceService(
                accessLogRepository,
                userRepository,
                campusTimeConfig
        );

        testUser = new User();
        testUser.setId(1L);
        testUser.setEmail("test@example.com");
        testUser.setFullName("Test User");
        testUser.setRole(Role.STUDENT);
    }

    private AccessLog createLog(
            Instant timestamp,
            AccessLog.AccessType type) {

        return AccessLog.builder()
                .id(1L)
                .cardUid("CARD123")
                .gateId("GATE01")
                .accessType(type)
                .status(AccessLog.AccessStatus.GRANTED)
                .timestamp(timestamp)
                .user(testUser)
                .build();
    }

    @Test
    void dailyReport_UsesCampusTimezoneForMidnightBoundary() {
        LocalDate date = LocalDate.of(2026, 12, 12);

        Instant start = Instant.parse("2026-12-11T18:30:00Z");
        Instant nextDay = Instant.parse("2026-12-12T18:30:00Z");

        Instant entry = Instant.parse("2026-12-11T18:31:00Z");
        Instant exit = Instant.parse("2026-12-12T17:00:00Z");

        when(accessLogRepository.findByTimeRangeExclusive(start, nextDay))
                .thenReturn(List.of(
                        createLog(entry, AccessLog.AccessType.ENTRY),
                        createLog(exit, AccessLog.AccessType.EXIT)
                ));

        List<AttendanceReportResponse> reports =
                attendanceService.getDailyAttendanceReport(date);

        assertEquals(1, reports.size());
        assertEquals(date, reports.get(0).getDate());
        assertEquals(
                LocalDateTime.of(2026, 12, 12, 0, 1),
                reports.get(0).getFirstEntry()
        );

        verify(accessLogRepository)
                .findByTimeRangeExclusive(start, nextDay);
    }

    @Test
    void dailyReport_ConvertsTimestampsToCampusLocalTime() {
        LocalDate date = LocalDate.of(2026, 12, 12);

        Instant start = Instant.parse("2026-12-11T18:30:00Z");
        Instant nextDay = Instant.parse("2026-12-12T18:30:00Z");

        Instant entry = Instant.parse("2026-12-12T03:30:00Z");
        Instant exit = Instant.parse("2026-12-12T10:30:00Z");

        when(accessLogRepository.findByTimeRangeExclusive(start, nextDay))
                .thenReturn(List.of(
                        createLog(entry, AccessLog.AccessType.ENTRY),
                        createLog(exit, AccessLog.AccessType.EXIT)
                ));

        List<AttendanceReportResponse> reports =
                attendanceService.getDailyAttendanceReport(date);

        assertEquals(
                LocalDateTime.of(2026, 12, 12, 9, 0),
                reports.get(0).getFirstEntry()
        );

        assertEquals(
                LocalDateTime.of(2026, 12, 12, 16, 0),
                reports.get(0).getLastExit()
        );

        assertEquals("PRESENT", reports.get(0).getStatus());
    }

    @Test
    void dailyReport_UsesExclusiveNextDayBoundary() {
        LocalDate date = LocalDate.of(2026, 12, 12);

        Instant start = Instant.parse("2026-12-11T18:30:00Z");
        Instant nextDay = Instant.parse("2026-12-12T18:30:00Z");

        when(accessLogRepository.findByTimeRangeExclusive(start, nextDay))
                .thenReturn(List.of());

        List<AttendanceReportResponse> reports =
                attendanceService.getDailyAttendanceReport(date);

        assertTrue(reports.isEmpty());

        verify(accessLogRepository, times(1))
                .findByTimeRangeExclusive(start, nextDay);
    }

    @Test
    void userAttendanceReport_GroupsLogsByCampusLocalDate() {
        LocalDate startDate = LocalDate.of(2026, 12, 12);
        LocalDate endDate = LocalDate.of(2026, 12, 13);

        Instant start = Instant.parse("2026-12-11T18:30:00Z");
        Instant end = Instant.parse("2026-12-13T18:30:00Z");

        Instant entry = Instant.parse("2026-12-12T03:30:00Z");

        when(accessLogRepository.findByUserIdAndTimeRangeExclusive(
                1L, start, end))
                .thenReturn(List.of(
                        createLog(entry, AccessLog.AccessType.ENTRY)
                ));

        when(userRepository.findById(1L))
                .thenReturn(Optional.of(testUser));

        List<AttendanceReportResponse> reports =
                attendanceService.getUserAttendanceReport(
                        1L, startDate, endDate);

        assertEquals(1, reports.size());
        assertEquals(startDate, reports.get(0).getDate());
        assertEquals(
                LocalDateTime.of(2026, 12, 12, 9, 0),
                reports.get(0).getFirstEntry()
        );
        assertEquals("IN_CAMPUS", reports.get(0).getStatus());
    }

    @Test
    void invalidCampusTimezone_IsRejected() {
        assertThrows(
                IllegalArgumentException.class,
                () -> campusTimeConfig.setTimeZone("Invalid/Timezone")
        );
    }
}
