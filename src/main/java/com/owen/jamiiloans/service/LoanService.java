package com.owen.jamiiloans.service;

import com.owen.jamiiloans.dto.LoanApplicationRequest;
import com.owen.jamiiloans.dto.LoanApprovalRequest;
import com.owen.jamiiloans.dto.LoanResponse;
import com.owen.jamiiloans.dto.UserResponse;
import com.owen.jamiiloans.entity.*;
import com.owen.jamiiloans.exception.BusinessException;
import com.owen.jamiiloans.exception.NotFoundException;
import com.owen.jamiiloans.repository.LoanRepository;
import com.owen.jamiiloans.repository.TransactionLogRepository;
import com.owen.jamiiloans.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class LoanService {

    private final LoanRepository loanRepository;
    private final UserRepository userRepository;
    private final TransactionLogRepository transactionLogRepository;
    private final MpesaService mpesaService;

    @Value("${loan.interest-rate}")
    private Double interestRate;

    @Transactional
    public LoanResponse initiateLoan(LoanApplicationRequest request, Long initiatorId) {
        User customer = userRepository.findById(request.getCustomerId())
                .orElseThrow(() -> new NotFoundException("Customer not found"));

        User initiator = userRepository.findById(initiatorId)
                .orElseThrow(() -> new NotFoundException("Initiator not found"));

        if (customer.getRole() != UserRole.CUSTOMER) {
            throw new BusinessException("Only customers can apply for loans");
        }

        // Check for active loans
        List<Loan> activeLoans = loanRepository.findByCustomerIdAndStatus(
                customer.getId(), LoanStatus.ACTIVE
        );
        if (!activeLoans.isEmpty()) {
            throw new BusinessException("Customer has an active loan");
        }

        // Calculate loan details
        BigDecimal principal = request.getPrincipalAmount();
        BigDecimal rate = BigDecimal.valueOf(interestRate / 100);
        Integer tenure = request.getTenureMonths();

        BigDecimal totalInterest = principal.multiply(rate)
                .multiply(BigDecimal.valueOf(tenure))
                .divide(BigDecimal.valueOf(12), 2, RoundingMode.HALF_UP);

        BigDecimal totalAmount = principal.add(totalInterest);
        BigDecimal monthlyInstallment = totalAmount.divide(
                BigDecimal.valueOf(tenure), 2, RoundingMode.HALF_UP
        );

        String loanNumber = "LN" + System.currentTimeMillis();

        Loan loan = Loan.builder()
                .loanNumber(loanNumber)
                .customer(customer)
                .principalAmount(principal)
                .interestRate(BigDecimal.valueOf(interestRate))
                .tenureMonths(tenure)
                .totalAmount(totalAmount)
                .monthlyInstallment(monthlyInstallment)
                .outstandingBalance(totalAmount)
                .paidAmount(BigDecimal.ZERO)
                .status(LoanStatus.PENDING_APPROVAL)
                .initiatedBy(initiator)
                .initiatedAt(LocalDateTime.now())
                .purpose(request.getPurpose())
                .build();

        loan = loanRepository.save(loan);
        log.info("Loan initiated: {} for customer: {}", loan.getLoanNumber(), customer.getEmail());

        logTransaction("LOAN_INITIATED", loan.getId(), principal, initiator,
                "Loan initiated for approval");

        return mapToLoanResponse(loan);
    }

    @Transactional
    public LoanResponse approveLoan(LoanApprovalRequest request, Long approverId) {
        Loan loan = loanRepository.findById(request.getLoanId())
                .orElseThrow(() -> new NotFoundException("Loan not found"));

        User approver = userRepository.findById(approverId)
                .orElseThrow(() -> new NotFoundException("Approver not found"));

        if (loan.getStatus() != LoanStatus.PENDING_APPROVAL) {
            throw new BusinessException("Loan is not pending approval");
        }

        if (request.getApproved()) {
            loan.setStatus(LoanStatus.ACTIVE);
            loan.setApprovedBy(approver);
            loan.setApprovedAt(LocalDateTime.now());
            loan.setDueDate(LocalDateTime.now().plusMonths(loan.getTenureMonths()));

            loan = loanRepository.save(loan);
            log.info("Loan approved: {}", loan.getLoanNumber());

            // Disburse funds via M-Pesa
            try {
                String transactionId = mpesaService.disburseLoan(loan);
                loan.setMpesaTransactionId(transactionId);
                loan.setStatus(LoanStatus.DISBURSED);
                loan.setDisbursedAt(LocalDateTime.now());
                loan = loanRepository.save(loan);

                logTransaction("LOAN_DISBURSED", loan.getId(),
                        loan.getPrincipalAmount(), approver, "Loan disbursed via M-Pesa: " + transactionId);
            } catch (Exception e) {
                log.error("Failed to disburse loan: {}", e.getMessage());
                logTransaction("DISBURSEMENT_FAILED", loan.getId(),
                        loan.getPrincipalAmount(), approver, "Disbursement failed: " + e.getMessage());
            }
        } else {
            loan.setStatus(LoanStatus.REJECTED);
            loan.setApprovedBy(approver);
            loan.setApprovedAt(LocalDateTime.now());
            loan.setRejectionReason(request.getRemarks());
            loan = loanRepository.save(loan);

            log.info("Loan rejected: {}", loan.getLoanNumber());
            logTransaction("LOAN_REJECTED", loan.getId(),
                    loan.getPrincipalAmount(), approver, "Loan rejected: " + request.getRemarks());
        }

        return mapToLoanResponse(loan);
    }

    public LoanResponse getLoan(Long loanId) {
        Loan loan = loanRepository.findById(loanId)
                .orElseThrow(() -> new NotFoundException("Loan not found"));
        return mapToLoanResponse(loan);
    }

    public List<LoanResponse> getCustomerLoans(Long customerId) {
        return loanRepository.findByCustomerId(customerId).stream()
                .map(this::mapToLoanResponse)
                .collect(Collectors.toList());
    }

    public List<LoanResponse> getLoansByStatus(LoanStatus status) {
        return loanRepository.findByStatus(status).stream()
                .map(this::mapToLoanResponse)
                .collect(Collectors.toList());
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
                .rejectionReason(loan.getRejectionReason())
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

    private void logTransaction(String type, Long entityId,
                                BigDecimal amount, User user, String description) {
        TransactionLog log = TransactionLog.builder()
                .transactionType(type)
                .entityType("LOAN")
                .entityId(entityId)
                .amount(amount)
                .user(user)
                .description(description)
                .status("SUCCESS")
                .build();
        transactionLogRepository.save(log);
    }
}
