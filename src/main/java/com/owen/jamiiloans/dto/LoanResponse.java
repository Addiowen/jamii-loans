package com.owen.jamiiloans.dto;

import com.owen.jamiiloans.entity.LoanStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanResponse {
    private Long id;
    private String loanNumber;
    private UserResponse customer;
    private BigDecimal principalAmount;
    private BigDecimal interestRate;
    private Integer tenureMonths;
    private BigDecimal totalAmount;
    private BigDecimal monthlyInstallment;
    private BigDecimal outstandingBalance;
    private BigDecimal paidAmount;
    private LoanStatus status;
    private UserResponse initiatedBy;
    private LocalDateTime initiatedAt;
    private UserResponse approvedBy;
    private LocalDateTime approvedAt;
    private LocalDateTime disbursedAt;
    private LocalDateTime dueDate;
    private String purpose;
    private String rejectionReason;
    private String mpesaTransactionId;
    private LocalDateTime createdAt;
}

