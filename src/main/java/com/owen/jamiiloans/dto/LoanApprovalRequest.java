package com.owen.jamiiloans.dto;

import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LoanApprovalRequest {
    @NotNull(message = "Loan ID is required")
    private Long loanId;

    @NotNull(message = "Approval status is required")
    private Boolean approved;

    private String remarks;
}
