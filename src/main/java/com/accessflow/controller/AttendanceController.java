package com.accessflow.controller;

import com.accessflow.dto.AttendanceReportResponse;
import com.accessflow.dto.AttendanceSummaryResponse;
import com.accessflow.service.AttendanceService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/attendance")
@RequiredArgsConstructor
public class AttendanceController {

    private final AttendanceService attendanceService;

    @GetMapping("/daily")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AttendanceReportResponse>> getDailyAttendance(
            @RequestParam LocalDate date) {
        return ResponseEntity.ok(attendanceService.getDailyAttendanceReport(date));
    }

    @GetMapping("/summary")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<AttendanceSummaryResponse> getAttendanceSummary(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        return ResponseEntity.ok(attendanceService.getAttendanceSummary(startDate, endDate));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<List<AttendanceReportResponse>> getUserAttendance(
            @PathVariable Long userId,
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        return ResponseEntity.ok(attendanceService.getUserAttendanceReport(userId, startDate, endDate));
    }

    @GetMapping("/my")
    @PreAuthorize("hasAnyRole('STUDENT', 'FACULTY')")
    public ResponseEntity<List<AttendanceReportResponse>> getMyAttendance(
            @RequestParam LocalDate startDate,
            @RequestParam LocalDate endDate) {
        // Get current user ID from security context
        // For now, we'll need to extract it from the authentication
        // This is a placeholder - would need UserSecurity integration
        return ResponseEntity.ok(List.of());
    }
}