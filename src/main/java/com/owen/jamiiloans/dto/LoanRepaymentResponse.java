package com.owen.jamiiloans.dto;

import com.owen.jamiiloans.entity.PaymentMethod;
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
public class LoanRepaymentResponse {
    private Long id;
    private Long loanId;
    private BigDecimal amount;
    private BigDecimal principalPaid;
    private BigDecimal interestPaid;
    private BigDecimal penaltyPaid;
    private LocalDateTime paymentDate;
    private PaymentMethod paymentMethod;
    private String transactionReference;
    private String remarks;
}
