package com.owen.jamiiloans.service;

import com.owen.jamiiloans.dto.LoanRepaymentRequest;
import com.owen.jamiiloans.dto.LoanRepaymentResponse;
import com.owen.jamiiloans.entity.*;
import com.owen.jamiiloans.exception.BusinessException;
import com.owen.jamiiloans.exception.NotFoundException;
import com.owen.jamiiloans.repository.LoanRepaymentRepository;
import com.owen.jamiiloans.repository.LoanRepository;
import com.owen.jamiiloans.repository.TransactionLogRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class RepaymentService {

    private final LoanRepository loanRepository;
    private final LoanRepaymentRepository repaymentRepository;
    private final TransactionLogRepository transactionLogRepository;

    @Transactional
    public LoanRepaymentResponse recordRepayment(LoanRepaymentRequest request) {
        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new NotFoundException("Loan not found"));

        if (loan.getStatus() != LoanStatus.ACTIVE &&
                loan.getStatus() != LoanStatus.DISBURSED) {
            throw new BusinessException(
                    "Cannot make repayment for loan with status: " + loan.getStatus()
            );
        }

        BigDecimal paymentAmount = request.getAmount();
        BigDecimal outstandingBalance = loan.getOutstandingBalance();

        if (paymentAmount.compareTo(outstandingBalance) > 0) {
            throw new BusinessException(
                    "Payment amount exceeds outstanding balance"
            );
        }

        // Calculate principal and interest components
        BigDecimal remainingPrincipal = loan.getPrincipalAmount()
                .subtract(loan.getPaidAmount() != null ? loan.getPaidAmount() : BigDecimal.ZERO);

        BigDecimal interestComponent = loan.getTotalAmount()
                .subtract(loan.getPrincipalAmount());

        BigDecimal interestPaid = BigDecimal.ZERO;
        BigDecimal principalPaid = paymentAmount;

        // Simple interest allocation (can be enhanced with more complex logic)
        assert loan.getPaidAmount() != null;
        if (loan.getPaidAmount().compareTo(BigDecimal.ZERO) == 0) {
            // First payment - allocate proportionally
            BigDecimal interestRatio = interestComponent.divide(
                    loan.getTotalAmount(), 4, java.math.RoundingMode.HALF_UP
            );
            interestPaid = paymentAmount.multiply(interestRatio)
                    .setScale(2, java.math.RoundingMode.HALF_UP);
            principalPaid = paymentAmount.subtract(interestPaid);
        }

        // Create repayment record
        LoanRepayment repayment = LoanRepayment.builder()
                .loan(loan)
                .amount(paymentAmount)
                .principalPaid(principalPaid)
                .interestPaid(interestPaid)
                .penaltyPaid(BigDecimal.ZERO)
                .paymentDate(LocalDateTime.now())
                .paymentMethod(request.getPaymentMethod())
                .transactionReference(request.getTransactionReference())
                .remarks(request.getRemarks())
                .build();

        repayment = repaymentRepository.save(repayment);

        // Update loan
        BigDecimal newOutstanding = outstandingBalance.subtract(paymentAmount);
        BigDecimal newPaidAmount = (loan.getPaidAmount() != null ?
                loan.getPaidAmount() : BigDecimal.ZERO).add(paymentAmount);

        loan.setOutstandingBalance(newOutstanding);
        loan.setPaidAmount(newPaidAmount);

        if (newOutstanding.compareTo(BigDecimal.ZERO) == 0) {
            loan.setStatus(LoanStatus.CLOSED);
            log.info("Loan {} fully paid and closed", loan.getLoanNumber());
        } else {
            loan.setStatus(LoanStatus.ACTIVE);
        }

        loanRepository.save(loan);

        // Log transaction
        logTransaction(loan.getId(), paymentAmount,
                "Loan repayment via " + request.getPaymentMethod());

        log.info("Repayment recorded for loan {}: KES {}",
                loan.getLoanNumber(), paymentAmount);

        return mapToRepaymentResponse(repayment);
    }

    public List<LoanRepaymentResponse> getLoanRepayments(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Loan not found"));

        return repaymentRepository.findByLoanIdOrderByPaymentDateDesc(loanId).stream()
                .map(this::mapToRepaymentResponse)
                .collect(Collectors.toList());
    }

    private LoanRepaymentResponse mapToRepaymentResponse(LoanRepayment repayment) {
        return LoanRepaymentResponse.builder()
                .id(repayment.getId())
                .loanId(repayment.getLoan().getId())
                .amount(repayment.getAmount())
                .principalPaid(repayment.getPrincipalPaid())
                .interestPaid(repayment.getInterestPaid())
                .penaltyPaid(repayment.getPenaltyPaid())
                .paymentDate(repayment.getPaymentDate())
                .paymentMethod(repayment.getPaymentMethod())
                .transactionReference(repayment.getTransactionReference())
                .remarks(repayment.getRemarks())
                .build();
    }

    private void logTransaction(Long entityId,
                                BigDecimal amount, String description) {
        TransactionLog log = TransactionLog.builder()
                .transactionType("REPAYMENT")
                .entityType("LOAN")
                .entityId(entityId)
                .amount(amount)
                .user(null)
                .description(description)
                .status("SUCCESS")
                .build();
        transactionLogRepository.save(log);
    }
}
