package com.owen.jamiiloans.service;

import com.owen.jamiiloans.dto.UserResponse;
import com.owen.jamiiloans.entity.User;
import com.owen.jamiiloans.entity.UserRole;
import com.owen.jamiiloans.exception.NotFoundException;
import com.owen.jamiiloans.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class UserService {

    private final UserRepository userRepository;

    public UserResponse getUser(Long id) {
        User user = userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("User not found"));
        return mapToUserResponse(user);
    }

    public UserResponse getUserByEmail(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
        return mapToUserResponse(user);
    }

    public List<UserResponse> getAllCustomers() {
        return userRepository.findByRole(UserRole.CUSTOMER).stream()
                .map(this::mapToUserResponse)
                .collect(Collectors.toList());
    }

    private UserResponse mapToUserResponse(User user) {
        return UserResponse.builder()
                .id(user.getId())
                .email(user.getEmail())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .phoneNumber(user.getPhoneNumber())
                .nationalId(user.getNationalId())
                .role(user.getRole())
                .status(user.getStatus())
                .address(user.getAddress())
                .creditLimit(user.getCreditLimit())
                .creditScore(user.getCreditScore())
                .createdAt(user.getCreatedAt())
                .build();
    }
}

