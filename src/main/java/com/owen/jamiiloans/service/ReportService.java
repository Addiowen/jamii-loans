package com.owen.jamiiloans.service;

import com.owen.jamiiloans.dto.LoanReportResponse;
import com.owen.jamiiloans.dto.LoanResponse;
import com.owen.jamiiloans.dto.UserResponse;
import com.owen.jamiiloans.entity.Loan;
import com.owen.jamiiloans.entity.LoanStatus;
import com.owen.jamiiloans.entity.ReportPeriod;
import com.owen.jamiiloans.entity.User;
import com.owen.jamiiloans.repository.LoanRepaymentRepository;
import com.owen.jamiiloans.repository.LoanRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class ReportService {

    private final LoanRepository loanRepository;
    private final LoanRepaymentRepository repaymentRepository;

    /**
     * Generate daily report
     */
    public LoanReportResponse generateDailyReport(LocalDate date) {
        LocalDateTime startDate = date.atStartOfDay();
        LocalDateTime endDate = date.atTime(LocalTime.MAX);

        return generateReport(startDate, endDate, ReportPeriod.DAILY);
    }

    /**
     * Generate weekly report
     */
    public LoanReportResponse generateWeeklyReport(LocalDate weekStart) {
        LocalDateTime startDate = weekStart.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                .atStartOfDay();
        LocalDateTime endDate = startDate.plusDays(6).toLocalDate().atTime(LocalTime.MAX);

        return generateReport(startDate, endDate, ReportPeriod.WEEKLY);
    }

    /**
     * Generate monthly report
     */
    public LoanReportResponse generateMonthlyReport(int year, int month) {
        LocalDateTime startDate = LocalDate.of(year, month, 1).atStartOfDay();
        LocalDateTime endDate = startDate.toLocalDate()
                .with(TemporalAdjusters.lastDayOfMonth())
                .atTime(LocalTime.MAX);

        return generateReport(startDate, endDate, ReportPeriod.MONTHLY);
    }

    /**
     * Generate custom period report
     */
    public LoanReportResponse generateCustomReport(LocalDateTime startDate, LocalDateTime endDate) {
        return generateReport(startDate, endDate, ReportPeriod.CUSTOM);
    }

    /**
     * Core report generation logic
     */
    private LoanReportResponse generateReport(LocalDateTime startDate,
                                              LocalDateTime endDate,
                                              ReportPeriod period) {

        log.info("Generating {} report from {} to {}", period, startDate, endDate);

        // Get loans in the period
        List<LoanStatus> activeStatuses = Arrays.asList(
                LoanStatus.PENDING_APPROVAL,
                LoanStatus.APPROVED,
                LoanStatus.DISBURSED,
                LoanStatus.ACTIVE,
                LoanStatus.CLOSED,
                LoanStatus.DEFAULTED,
                LoanStatus.REJECTED
        );

        List<Loan> loans = loanRepository.findLoansByStatusAndDateRange(
                activeStatuses, startDate, endDate
        );

        // Calculate statistics
        Long totalLoans = (long) loans.size();
        Long pendingLoans = countByStatus(loans, LoanStatus.PENDING_APPROVAL);
        Long approvedLoans = countByStatus(loans, LoanStatus.APPROVED);
        Long disbursedLoans = countByStatus(loans, LoanStatus.DISBURSED);
        Long activeLoans = countByStatus(loans, LoanStatus.ACTIVE);
        Long closedLoans = countByStatus(loans, LoanStatus.CLOSED);
        Long defaultedLoans = countByStatus(loans, LoanStatus.DEFAULTED);

        // Financial statistics
        BigDecimal totalDisbursedAmount = loans.stream()
                .filter(l -> l.getStatus() == LoanStatus.DISBURSED ||
                        l.getStatus() == LoanStatus.ACTIVE ||
                        l.getStatus() == LoanStatus.CLOSED)
                .map(Loan::getPrincipalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstandingBalance = loans.stream()
                .filter(l -> l.getStatus() == LoanStatus.ACTIVE ||
                        l.getStatus() == LoanStatus.DISBURSED)
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Calculate collections in the period
        BigDecimal totalCollectedAmount = repaymentRepository
                .sumRepaymentsByDateRange(startDate, endDate);

        if (totalCollectedAmount == null) {
            totalCollectedAmount = BigDecimal.ZERO;
        }

        // Calculate arrears (overdue loans)
        List<Loan> overdueLoans = loanRepository.findOverdueLoans(
                LoanStatus.ACTIVE, LocalDateTime.now()
        );

        BigDecimal totalArrearsAmount = overdueLoans.stream()
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Map loans to response
        List<LoanResponse> loanResponses = loans.stream()
                .map(this::mapToLoanResponse)
                .collect(Collectors.toList());

        return LoanReportResponse.builder()
                .reportDate(LocalDateTime.now())
                .period(period)
                .startDate(startDate)
                .endDate(endDate)
                .totalLoans(totalLoans)
                .pendingLoans(pendingLoans)
                .approvedLoans(approvedLoans)
                .disbursedLoans(disbursedLoans)
                .activeLoans(activeLoans)
                .closedLoans(closedLoans)
                .defaultedLoans(defaultedLoans)
                .totalDisbursedAmount(totalDisbursedAmount)
                .totalOutstandingBalance(totalOutstandingBalance)
                .totalCollectedAmount(totalCollectedAmount)
                .totalArrearsAmount(totalArrearsAmount)
                .loans(loanResponses)
                .build();
    }

    /**
     * Get summary statistics for dashboard
     */
    public Map<String, Object> getDashboardStats() {
        Map<String, Object> stats = new java.util.HashMap<>();

        // Loan counts by status
        stats.put("pendingLoans", loanRepository.countByStatus(LoanStatus.PENDING_APPROVAL));
        stats.put("activeLoans", loanRepository.countByStatus(LoanStatus.ACTIVE));
        stats.put("disbursedLoans", loanRepository.countByStatus(LoanStatus.DISBURSED));
        stats.put("closedLoans", loanRepository.countByStatus(LoanStatus.CLOSED));
        stats.put("defaultedLoans", loanRepository.countByStatus(LoanStatus.DEFAULTED));

        // Financial totals
        BigDecimal totalDisbursed = loanRepository.sumPrincipalByStatus(LoanStatus.DISBURSED);
        BigDecimal totalActive = loanRepository.sumPrincipalByStatus(LoanStatus.ACTIVE);

        List<LoanStatus> outstandingStatuses = Arrays.asList(
                LoanStatus.DISBURSED, LoanStatus.ACTIVE
        );
        BigDecimal totalOutstanding = loanRepository.sumOutstandingBalanceByStatuses(outstandingStatuses);

        stats.put("totalDisbursedAmount", totalDisbursed != null ? totalDisbursed : BigDecimal.ZERO);
        stats.put("totalActiveAmount", totalActive != null ? totalActive : BigDecimal.ZERO);
        stats.put("totalOutstandingAmount", totalOutstanding != null ? totalOutstanding : BigDecimal.ZERO);

        // Arrears
        List<Loan> overdueLoans = loanRepository.findOverdueLoans(
                LoanStatus.ACTIVE, LocalDateTime.now()
        );

        BigDecimal totalArrears = overdueLoans.stream()
                .map(Loan::getOutstandingBalance)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        stats.put("arrearsCount", (long) overdueLoans.size());
        stats.put("arrearsAmount", totalArrears);

        return stats;
    }

    /**
     * Get all overdue loans (arrears)
     */
    public List<LoanResponse> getArrearsLoans() {
        List<Loan> overdueLoans = loanRepository.findOverdueLoans(
                LoanStatus.ACTIVE, LocalDateTime.now()
        );

        return overdueLoans.stream()
                .map(this::mapToLoanResponse)
                .collect(Collectors.toList());
    }

    /**
     * Get paid loans
     */
    public List<LoanResponse> getPaidLoans() {
        return loanRepository.findByStatus(LoanStatus.CLOSED).stream()
                .map(this::mapToLoanResponse)
                .collect(Collectors.toList());
    }

    private Long countByStatus(List<Loan> loans, LoanStatus status) {
        return loans.stream()
                .filter(l -> l.getStatus() == status)
                .count();
    }

    private LoanResponse mapToLoanResponse(Loan loan) {
        return LoanResponse.builder()
                .id(loan.getId())
                .loanNumber(loan.getLoanNumber())
                .customer(mapToUserResponse(loan.getCustomer()))
                .principalAmount(loan.getPrincipalAmount())
                .interestRate(loan.getInterestRate())
                .tenureMonths(loan.getTenureMonths())
                .totalAmount(loan.getTotalAmount())
                .monthlyInstallment(loan.getMonthlyInstallment())
                .outstandingBalance(loan.getOutstandingBalance())
                .paidAmount(loan.getPaidAmount())
                .status(loan.getStatus())
                .initiatedBy(loan.getInitiatedBy() != null ? mapToUserResponse(loan.getInitiatedBy()) : null)
                .initiatedAt(loan.getInitiatedAt())
                .approvedBy(loan.getApprovedBy() != null ? mapToUserResponse(loan.getApprovedBy()) : null)
                .approvedAt(loan.getApprovedAt())
                .disbursedAt(loan.getDisbursedAt())
                .dueDate(loan.getDueDate())
                .purpose(loan.getPurpose())
                .mpesaTransactionId(loan.getMpesaTransactionId())
                .createdAt(loan.getCreatedAt())
                .build();
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhoneNumber())
                .build();
    }
}
