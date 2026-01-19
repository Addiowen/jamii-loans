package com.owen.jamiiloans.dto;

import com.owen.jamiiloans.entity.UserRole;
import com.owen.jamiiloans.entity.UserStatus;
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
public class UserResponse {
    private Long id;
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private String nationalId;
    private UserRole role;
    private UserStatus status;
    private String address;
    private BigDecimal creditLimit;
    private BigDecimal creditScore;
    private LocalDateTime createdAt;
}
