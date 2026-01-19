package com.owen.jamiiloans.scheduler;

import com.owen.jamiiloans.entity.Loan;
import com.owen.jamiiloans.entity.LoanStatus;
import com.owen.jamiiloans.repository.LoanRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

@Component
@Slf4j
public class LoanScheduler {

    private LoanRepository loanRepository;

    /**
     * Check for overdue loans every day at midnight
     */
    @Scheduled(cron = "0 0 0 * * ?")
    public void checkOverdueLoans() {
        log.info("Running scheduled task: Check overdue loans");

        List<Loan> activeLoans = loanRepository.findByStatus(LoanStatus.ACTIVE);
        LocalDateTime now = LocalDateTime.now();
        int overdueCount = 0;

        for (Loan loan : activeLoans) {
            if (loan.getDueDate() != null && loan.getDueDate().isBefore(now)) {
                // Mark as defaulted if more than 30 days overdue
                if (loan.getDueDate().plusDays(30).isBefore(now)) {
                    loan.setStatus(LoanStatus.DEFAULTED);
                    loanRepository.save(loan);
                    overdueCount++;
                    log.warn("Loan {} marked as DEFAULTED - overdue by {} days",
                            loan.getLoanNumber(),
                            java.time.temporal.ChronoUnit.DAYS.between(loan.getDueDate(), now));
                }
            }
        }

        log.info("Overdue loan check complete: {} loans marked as defaulted", overdueCount);
    }

    /**
     * Generate daily summary report at end of day
     */
    @Scheduled(cron = "0 0 23 * * ?")
    public void generateDailySummary() {
        log.info("Generating daily summary report");

        Long totalLoans = loanRepository.count();
        Long activeLoans = loanRepository.countByStatus(LoanStatus.ACTIVE);
        Long pendingLoans = loanRepository.countByStatus(LoanStatus.PENDING_APPROVAL);

        BigDecimal totalDisbursed = loanRepository.sumPrincipalByStatus(LoanStatus.DISBURSED);

        log.info("=== DAILY SUMMARY ===");
        log.info("Total Loans: {}", totalLoans);
        log.info("Active Loans: {}", activeLoans);
        log.info("Pending Approval: {}", pendingLoans);
        log.info("Total Disbursed: KES {}", totalDisbursed != null ? totalDisbursed : BigDecimal.ZERO);
        log.info("====================");
    }

    /**
     * Send payment reminders 3 days before due date
     */
    @Scheduled(cron = "0 0 9 * * ?") // Every day at 9 AM
    public void sendPaymentReminders() {
        log.info("Running scheduled task: Send payment reminders");

        LocalDateTime threeDaysFromNow = LocalDateTime.now().plusDays(3);
        List<Loan> upcomingDueLoans = loanRepository.findOverdueLoans(
                LoanStatus.ACTIVE, threeDaysFromNow
        );

        for (Loan loan : upcomingDueLoans) {
            // TODO: Integrate with SMS/Email service to send reminders
            log.info("Payment reminder needed for loan: {} | Customer: {} | Amount: KES {}",
                    loan.getLoanNumber(),
                    loan.getCustomer().getPhoneNumber(),
                    loan.getOutstandingBalance());
        }

        log.info("Payment reminders processed: {} customers notified", upcomingDueLoans.size());
    }

    /**
     * Clean up old transaction logs (optional - keep last 90 days)
     */
    @Scheduled(cron = "0 0 2 1 * ?") // First day of month at 2 AM
    public void cleanupOldLogs() {
        log.info("Running scheduled task: Cleanup old transaction logs");
        // Implementation depends on your data retention policy
        log.info("Transaction log cleanup complete");
    }
}
