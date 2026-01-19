package com.owen.jamiiloans.controller;

import com.owen.jamiiloans.dto.ApiResponse;
import com.owen.jamiiloans.dto.LoanReportResponse;
import com.owen.jamiiloans.dto.LoanResponse;
import com.owen.jamiiloans.service.ReportService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/reports")
@RequiredArgsConstructor
@Tag(name = "Reports", description = "Reporting and analytics endpoints")
public class ReportController {

    private final ReportService reportService;

    @GetMapping("/daily")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Generate daily report", description = "Generate loan report for a specific day")
    public ResponseEntity<ApiResponse<LoanReportResponse>> getDailyReport(
            @Parameter(description = "Report date (YYYY-MM-DD)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        LoanReportResponse report = reportService.generateDailyReport(date);
        return ResponseEntity.ok(ApiResponse.success(report, "Daily report generated"));
    }

    @GetMapping("/weekly")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Generate weekly report", description = "Generate loan report for a week starting from specified date")
    public ResponseEntity<ApiResponse<LoanReportResponse>> getWeeklyReport(
            @Parameter(description = "Week start date (YYYY-MM-DD)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate weekStart
    ) {
        LoanReportResponse report = reportService.generateWeeklyReport(weekStart);
        return ResponseEntity.ok(ApiResponse.success(report, "Weekly report generated"));
    }

    @GetMapping("/monthly")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Generate monthly report", description = "Generate loan report for a specific month")
    public ResponseEntity<ApiResponse<LoanReportResponse>> getMonthlyReport(
            @Parameter(description = "Year (YYYY)") @RequestParam int year,
            @Parameter(description = "Month (1-12)") @RequestParam int month
    ) {
        LoanReportResponse report = reportService.generateMonthlyReport(year, month);
        return ResponseEntity.ok(ApiResponse.success(report, "Monthly report generated"));
    }

    @GetMapping("/custom")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Generate custom report", description = "Generate loan report for a custom date range")
    public ResponseEntity<ApiResponse<LoanReportResponse>> getCustomReport(
            @Parameter(description = "Start date (ISO format)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime startDate,
            @Parameter(description = "End date (ISO format)")
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime endDate
    ) {
        LoanReportResponse report = reportService.generateCustomReport(startDate, endDate);
        return ResponseEntity.ok(ApiResponse.success(report, "Custom report generated"));
    }

    @GetMapping("/dashboard")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Get dashboard statistics", description = "Retrieve real-time dashboard statistics")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getDashboardStats() {
        Map<String, Object> stats = reportService.getDashboardStats();
        return ResponseEntity.ok(ApiResponse.success(stats, "Dashboard stats retrieved"));
    }

    @GetMapping("/arrears")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Get overdue loans", description = "Retrieve all loans that are overdue (arrears)")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getArrearsLoans() {
        List<LoanResponse> loans = reportService.getArrearsLoans();
        return ResponseEntity.ok(ApiResponse.success(loans, "Arrears loans retrieved"));
    }

    @GetMapping("/paid")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Get paid loans", description = "Retrieve all fully paid/closed loans")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getPaidLoans() {
        List<LoanResponse> loans = reportService.getPaidLoans();
        return ResponseEntity.ok(ApiResponse.success(loans, "Paid loans retrieved"));
    }
}
