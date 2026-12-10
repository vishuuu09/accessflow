package com.accessflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceReportResponse {

    private Long userId;
    private String userEmail;
    private String userFullName;
    private LocalDate date;
    private LocalDateTime firstEntry;
    private LocalDateTime lastExit;
    private Integer totalEntries;
    private Integer totalExits;
    private String status; // PRESENT, ABSENT, IN_CAMPUS
}