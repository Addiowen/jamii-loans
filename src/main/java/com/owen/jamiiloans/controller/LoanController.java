package com.owen.jamiiloans.controller;

import com.owen.jamiiloans.dto.*;
import com.owen.jamiiloans.entity.LoanStatus;
import com.owen.jamiiloans.service.LoanService;
import com.owen.jamiiloans.service.RepaymentService;
import com.owen.jamiiloans.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/loans")
@RequiredArgsConstructor
@Tag(name = "Loans", description = "Loan management endpoints")
public class LoanController {

    private final LoanService loanService;
    private final RepaymentService repaymentService;
    private final UserService userService;

    @PostMapping("/request")
    @Operation(
            summary = "Request a loan (Customer)",
            description = "Customer requests a loan which will be reviewed by a loan officer"
    )
    public ResponseEntity<ApiResponse<LoanResponse>> requestLoan(
            @Valid @RequestBody CustomerLoanApplicationRequest request
    ) {
        Long customerId = getCurrentUserId();

        LoanApplicationRequest internalRequest = LoanApplicationRequest.builder()
                .customerId(customerId)
                .principalAmount(request.getPrincipalAmount())
                .tenureMonths(request.getTenureMonths())
                .purpose(request.getPurpose())
                .build();

        LoanResponse loan = loanService.initiateLoan(internalRequest, customerId);

        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(loan, "Loan request submitted successfully"));
    }

    @PostMapping("/initiate")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'ADMIN')")
    @Operation(
            summary = "Initiate a loan",
            description = "Loan officer initiates a new loan application for a customer"
    )
    public ResponseEntity<ApiResponse<LoanResponse>> initiateLoan(
            @Valid @RequestBody LoanApplicationRequest request
    ) {
        Long initiatorId = getCurrentUserId();
        LoanResponse loan = loanService.initiateLoan(request, initiatorId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(loan, "Loan initiated successfully"));
    }

    @PostMapping("/approve")
    @PreAuthorize("hasAnyAuthority('APPROVER', 'ADMIN')")
    @Operation(
            summary = "Approve or reject loan",
            description = "Approver reviews and approves/rejects a loan application"
    )
    public ResponseEntity<ApiResponse<LoanResponse>> approveLoan(
            @Valid @RequestBody LoanApprovalRequest request
    ) {
        Long approverId = getCurrentUserId();
        LoanResponse loan = loanService.approveLoan(request, approverId);
        return ResponseEntity.ok(ApiResponse.success(loan, "Loan processed successfully"));
    }

    @GetMapping("/{id}")
    @Operation(summary = "Get loan details", description = "Retrieve loan details by loan ID")
    public ResponseEntity<ApiResponse<LoanResponse>> getLoan(
            @Parameter(description = "Loan ID") @PathVariable Long id
    ) {
        LoanResponse loan = loanService.getLoan(id);
        return ResponseEntity.ok(ApiResponse.success(loan, "Loan retrieved"));
    }

    @GetMapping("/customer/{customerId}")
    @Operation(summary = "Get customer loans", description = "Retrieve all loans for a specific customer")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getCustomerLoans(
            @Parameter(description = "Customer ID") @PathVariable Long customerId
    ) {
        List<LoanResponse> loans = loanService.getCustomerLoans(customerId);
        return ResponseEntity.ok(ApiResponse.success(loans, "Customer loans retrieved"));
    }

    @GetMapping("/my-loans")
    @PreAuthorize("hasAuthority('CUSTOMER')")
    @Operation(summary = "Get my loans", description = "Retrieve all loans for the authenticated customer")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getMyLoans() {
        Long customerId = getCurrentUserId();
        List<LoanResponse> loans = loanService.getCustomerLoans(customerId);
        return ResponseEntity.ok(ApiResponse.success(loans, "Your loans retrieved"));
    }

    @GetMapping("/status/{status}")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'APPROVER', 'ADMIN')")
    @Operation(summary = "Get loans by status", description = "Retrieve all loans with a specific status")
    public ResponseEntity<ApiResponse<List<LoanResponse>>> getLoansByStatus(
            @Parameter(description = "Loan status") @PathVariable LoanStatus status
    ) {
        List<LoanResponse> loans = loanService.getLoansByStatus(status);
        return ResponseEntity.ok(ApiResponse.success(loans, "Loans retrieved"));
    }

    @PostMapping("/repayment")
    @Operation(summary = "Record loan repayment", description = "Record a repayment for a loan")
    public ResponseEntity<ApiResponse<LoanRepaymentResponse>> makeRepayment(
            @Valid @RequestBody LoanRepaymentRequest request
    ) {
        LoanRepaymentResponse repayment = repaymentService.recordRepayment(request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success(repayment, "Repayment recorded successfully"));
    }

    @GetMapping("/{loanId}/repayments")
    @Operation(summary = "Get loan repayments", description = "Retrieve all repayments for a specific loan")
    public ResponseEntity<ApiResponse<List<LoanRepaymentResponse>>> getLoanRepayments(
            @Parameter(description = "Loan ID") @PathVariable Long loanId
    ) {
        List<LoanRepaymentResponse> repayments = repaymentService.getLoanRepayments(loanId);
        return ResponseEntity.ok(ApiResponse.success(repayments, "Repayments retrieved"));
    }

    private Long getCurrentUserId() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String email = auth.getName();
        return userService.getUserByEmail(email).getId();
    }
}