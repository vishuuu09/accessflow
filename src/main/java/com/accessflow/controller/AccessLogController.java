
package com.accessflow.controller;

import com.accessflow.dto.AccessLogRequest;
import com.accessflow.dto.AccessLogResponse;
import com.accessflow.service.AccessLogService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Set;

@RestController
@RequestMapping("/api/access")
@RequiredArgsConstructor
public class AccessLogController {

    private final AccessLogService accessLogService;

    private static final int DEFAULT_PAGE = 0;
    private static final int DEFAULT_SIZE = 20;
    private static final int MAX_SIZE = 100;

    private static final Set<String> ALLOWED_SORT_FIELDS = Set.of(
            "id", "timestamp", "createdAt", "gateId",
            "cardUid", "status", "accessType"
    );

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

    // Existing non-paginated endpoints retained.

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getAllLogs() {
        return ResponseEntity.ok(accessLogService.getAllLogs());
    }

    @GetMapping("/card/{cardUid}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByCardUid(
            @PathVariable String cardUid) {
        return ResponseEntity.ok(accessLogService.getLogsByCardUid(cardUid));
    }

    @GetMapping("/user/{userId}")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<List<AccessLogResponse>> getLogsByUserId(
            @PathVariable Long userId) {
        return ResponseEntity.ok(accessLogService.getLogsByUserId(userId));
    }

    @GetMapping("/gate/{gateId}")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByGateId(
            @PathVariable String gateId) {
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
        return ResponseEntity.ok(
                accessLogService.getLogsByGateAndTimeRange(gateId, startTime, endTime));
    }

    @GetMapping("/card/{cardUid}/range")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<List<AccessLogResponse>> getLogsByCardAndTimeRange(
            @PathVariable String cardUid,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(
                accessLogService.getLogsByCardAndTimeRange(cardUid, startTime, endTime));
    }

    @GetMapping("/user/{userId}/range")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<List<AccessLogResponse>> getLogsByUserAndTimeRange(
            @PathVariable Long userId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(
                accessLogService.getLogsByUserAndTimeRange(userId, startTime, endTime));
    }

    @GetMapping("/denied/range")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<List<AccessLogResponse>> getDeniedLogsByTimeRange(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime) {
        validateRange(startTime, endTime);
        return ResponseEntity.ok(
                accessLogService.getDeniedLogsByTimeRange(startTime, endTime));
    }

    // New paginated endpoints.

    @GetMapping("/paged")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AccessLogResponse>> getAllLogsPaged(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(accessLogService.getAllLogs(pageable));
    }

    @GetMapping("/card/{cardUid}/paged")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByCardUidPaged(
            @PathVariable String cardUid,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(accessLogService.getLogsByCardUid(cardUid, pageable));
    }

    @GetMapping("/user/{userId}/paged")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByUserIdPaged(
            @PathVariable Long userId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(accessLogService.getLogsByUserId(userId, pageable));
    }

    @GetMapping("/gate/{gateId}/paged")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByGateIdPaged(
            @PathVariable String gateId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        Pageable pageable = createPageable(page, size, sortBy, direction);
        return ResponseEntity.ok(accessLogService.getLogsByGateId(gateId, pageable));
    }

    @GetMapping("/range/paged")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByTimeRangePaged(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        validateRange(startTime, endTime);
        Pageable pageable = createPageable(page, size, sortBy, direction);

        return ResponseEntity.ok(
                accessLogService.getLogsByTimeRange(startTime, endTime, pageable));
    }

    @GetMapping("/gate/{gateId}/range/paged")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByGateAndTimeRangePaged(
            @PathVariable String gateId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        validateRange(startTime, endTime);
        Pageable pageable = createPageable(page, size, sortBy, direction);

        return ResponseEntity.ok(accessLogService.getLogsByGateAndTimeRange(
                gateId, startTime, endTime, pageable));
    }

    @GetMapping("/card/{cardUid}/range/paged")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY')")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByCardAndTimeRangePaged(
            @PathVariable String cardUid,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        validateRange(startTime, endTime);
        Pageable pageable = createPageable(page, size, sortBy, direction);

        return ResponseEntity.ok(accessLogService.getLogsByCardAndTimeRange(
                cardUid, startTime, endTime, pageable));
    }

    @GetMapping("/user/{userId}/range/paged")
    @PreAuthorize("hasAnyRole('ADMIN', 'FACULTY') or @userSecurity.isCurrentUser(#userId)")
    public ResponseEntity<Page<AccessLogResponse>> getLogsByUserAndTimeRangePaged(
            @PathVariable Long userId,
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        validateRange(startTime, endTime);
        Pageable pageable = createPageable(page, size, sortBy, direction);

        return ResponseEntity.ok(accessLogService.getLogsByUserAndTimeRange(
                userId, startTime, endTime, pageable));
    }

    @GetMapping("/denied/range/paged")
    @PreAuthorize("hasRole('ADMIN')")
    public ResponseEntity<Page<AccessLogResponse>> getDeniedLogsByTimeRangePaged(
            @RequestParam Instant startTime,
            @RequestParam Instant endTime,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "timestamp") String sortBy,
            @RequestParam(defaultValue = "desc") String direction) {

        validateRange(startTime, endTime);
        Pageable pageable = createPageable(page, size, sortBy, direction);

        return ResponseEntity.ok(
                accessLogService.getDeniedLogsByTimeRange(startTime, endTime, pageable));
    }

    private Pageable createPageable(
            int page, int size, String sortBy, String direction) {

        if (page < 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page must be zero or greater");
        }

        if (size < 1 || size > MAX_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Page size must be between 1 and " + MAX_SIZE);
        }

        if (!ALLOWED_SORT_FIELDS.contains(sortBy)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Unsupported sort field: " + sortBy);
        }

        Sort.Direction sortDirection;

        try {
            sortDirection = Sort.Direction.fromString(direction);
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST, "Sort direction must be 'asc' or 'desc'");
        }

        return PageRequest.of(page, size, Sort.by(sortDirection, sortBy));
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
