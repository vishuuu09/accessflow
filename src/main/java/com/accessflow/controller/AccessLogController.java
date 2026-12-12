package com.accessflow.controller;

import com.accessflow.dto.AccessLogRequest;
import com.accessflow.dto.AccessLogResponse;
import com.accessflow.service.AccessLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;

@RestController
@RequestMapping("/api/access")
@RequiredArgsConstructor
public class AccessLogController {

    private final AccessLogService accessLogService;

    @PostMapping("/scan")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<AccessLogResponse> processAccess(
            @Valid @RequestBody AccessLogRequest request,
            HttpServletRequest httpRequest) {
        String ipAddress = httpRequest.getRemoteAddr();
        String userAgent = httpRequest.getHeader("User-Agent");
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(accessLogService.processAccess(request, ipAddress, userAgent));
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getAllLogs() {
        return ResponseEntity.ok(accessLogService.getAllLogs());
    }

    @GetMapping("/card/{cardUid}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByCardUid(@PathVariable String cardUid) {
        return ResponseEntity.ok(accessLogService.getLogsByCardUid(cardUid));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<List<AccessLogResponse>> getLogsByUserId(@PathVariable Long userId) {
        return ResponseEntity.ok(accessLogService.getLogsByUserId(userId));
    }

    @GetMapping("/gate/{gateId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByGateId(@PathVariable String gateId) {
        return ResponseEntity.ok(accessLogService.getLogsByGateId(gateId));
    }

    @GetMapping("/range")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByTimeRange(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(accessLogService.getLogsByTimeRange(startTime, endTime));
    }

    @GetMapping("/gate/{gateId}/range")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByGateAndTimeRange(
            @PathVariable String gateId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(accessLogService.getLogsByGateAndTimeRange(gateId, startTime, endTime));
    }

    @GetMapping("/card/{cardUid}/range")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByCardAndTimeRange(
            @PathVariable String cardUid,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(accessLogService.getLogsByCardAndTimeRange(cardUid, startTime, endTime));
    }

    @GetMapping("/user/{userId}/range")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<List<AccessLogResponse>> getLogsByUserAndTimeRange(
            @PathVariable Long userId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(accessLogService.getLogsByUserAndTimeRange(userId, startTime, endTime));
    }

    @GetMapping("/denied/range")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getDeniedLogsByTimeRange(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(accessLogService.getDeniedLogsByTimeRange(startTime, endTime));
    }

    private void validateRange(Instant startTime, Instant endTime) {
        if (startTime.isAfter(endTime)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "startTime must be before or equal to endTime"
            );
        }
    }
}
