package com.owen.jamiiloans.dto;

import jakarta.validation.constraints.*;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CustomerLoanApplicationRequest {

    @NotNull(message = "Principal amount is required")
    @DecimalMin(value = "1000.0", message = "Minimum loan amount is KES 1,000")
    @DecimalMax(value = "1000000.0", message = "Maximum loan amount is KES 1,000,000")
    private BigDecimal principalAmount;

    @NotNull(message = "Tenure is required")
    @Min(1)
    @Max(60)
    private Integer tenureMonths;

    private String purpose;
}

