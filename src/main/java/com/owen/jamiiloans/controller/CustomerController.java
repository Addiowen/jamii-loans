package com.owen.jamiiloans.controller;

import com.owen.jamiiloans.dto.ApiResponse;
import com.owen.jamiiloans.dto.UserResponse;
import com.owen.jamiiloans.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/customers")
@RequiredArgsConstructor
@Tag(name = "Customers", description = "Customer management endpoints")
public class CustomerController {

    private final UserService userService;

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'ADMIN')")
    @Operation(summary = "Get customer by ID", description = "Retrieve customer details by customer ID")
    public ResponseEntity<ApiResponse<UserResponse>> getCustomer(
            @Parameter(description = "Customer ID") @PathVariable Long id
    ) {
        UserResponse user = userService.getUser(id);
        return ResponseEntity.ok(ApiResponse.success(user, "Customer retrieved"));
    }

    @GetMapping
    @PreAuthorize("hasAnyAuthority('LOAN_OFFICER', 'ADMIN')")
    @Operation(summary = "Get all customers", description = "Retrieve list of all customers")
    public ResponseEntity<ApiResponse<List<UserResponse>>> getAllCustomers() {
        List<UserResponse> customers = userService.getAllCustomers();
        return ResponseEntity.ok(ApiResponse.success(customers, "Customers retrieved"));
    }
}