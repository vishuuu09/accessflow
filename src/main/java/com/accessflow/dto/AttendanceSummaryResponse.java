package com.accessflow.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AttendanceSummaryResponse {

    private LocalDate startDate;
    private LocalDate endDate;
    private Long totalEntries;
    private Long totalExits;
    private Long uniqueUsers;
    private Long deniedAccess;
}