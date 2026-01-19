package com.owen.jamiiloans.controller;

import com.owen.jamiiloans.service.MpesaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/mpesa")
@RequiredArgsConstructor
@Tag(name = "M-Pesa", description = "M-Pesa callback endpoints")
public class MpesaCallbackController {

    private final MpesaService mpesaService;

    @PostMapping("/callback/result")
    @Operation(summary = "M-Pesa result callback", description = "Receives M-Pesa transaction results")
    public ResponseEntity<Void> handleCallback(@RequestBody Map<String, Object> callbackData) {
        mpesaService.handleCallback(callbackData);
        return ResponseEntity.ok().build();
    }

    @PostMapping("/callback/timeout")
    @Operation(summary = "M-Pesa timeout callback", description = "Receives M-Pesa transaction timeout notifications")
    public ResponseEntity<Void> handleTimeout(@RequestBody Map<String, Object> callbackData) {
        // Handle timeout
        return ResponseEntity.ok().build();
    }

    @PostMapping("/callback/payment")
    @Operation(summary = "M-Pesa payment callback", description = "Receives M-Pesa payment notifications")
    public ResponseEntity<Void> handlePaymentCallback(@RequestBody Map<String, Object> callbackData) {
        mpesaService.handleCallback(callbackData);
        return ResponseEntity.ok().build();
    }
}