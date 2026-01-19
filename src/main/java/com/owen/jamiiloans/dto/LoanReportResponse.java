package com.owen.jamiiloans.dto;

import com.owen.jamiiloans.entity.ReportPeriod;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanReportResponse {
    private LocalDateTime reportDate;
    private ReportPeriod period;
    private LocalDateTime startDate;
    private LocalDateTime endDate;

    // Loan Statistics
    private Long totalLoans;
    private Long pendingLoans;
    private Long approvedLoans;
    private Long disbursedLoans;
    private Long activeLoans;
    private Long closedLoans;
    private Long defaultedLoans;

    // Financial Statistics
    private BigDecimal totalDisbursedAmount;
    private BigDecimal totalOutstandingBalance;
    private BigDecimal totalCollectedAmount;
    private BigDecimal totalArrearsAmount;

    // Details
    private List<LoanResponse> loans;
}

