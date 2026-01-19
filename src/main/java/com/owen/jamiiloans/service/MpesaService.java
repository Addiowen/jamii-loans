package com.owen.jamiiloans.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.owen.jamiiloans.entity.Loan;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

@Service
@RequiredArgsConstructor
@Slf4j
public class MpesaService {

    @Value("${mpesa.consumer-key}")
    private String consumerKey;

    @Value("${mpesa.consumer-secret}")
    private String consumerSecret;

    @Value("${mpesa.shortcode}")
    private String shortcode;

    @Value("${mpesa.passkey}")
    private String passkey;

    @Value("${mpesa.initiator-name}")
    private String initiatorName;

    @Value("${mpesa.security-credential}")
    private String securityCredential;

    @Value("${mpesa.callback-url}")
    private String callbackUrl;

    @Value("${mpesa.api-url}")
    private String apiUrl;

    private final RestTemplate restTemplate = new RestTemplate();
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * Get OAuth access token from M-Pesa
     */
    private String getAccessToken() {
        try {
            String auth = consumerKey + ":" + consumerSecret;
            String encodedAuth = Base64.getEncoder()
                    .encodeToString(auth.getBytes(StandardCharsets.UTF_8));

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Basic " + encodedAuth);

            HttpEntity<String> entity = new HttpEntity<>(headers);

            String url = apiUrl + "/oauth/v1/generate?grant_type=client_credentials";
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.GET, entity, Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                return (String) response.getBody().get("access_token");
            }

            throw new RuntimeException("Failed to get M-Pesa access token");
        } catch (Exception e) {
            log.error("Error getting M-Pesa access token: {}", e.getMessage());
            throw new RuntimeException("M-Pesa authentication failed", e);
        }
    }

    /**
     * Disburse loan amount to customer's phone via M-Pesa B2C
     */
    public String disburseLoan(Loan loan) {
        try {
            String accessToken = getAccessToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + accessToken);

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("InitiatorName", initiatorName);
            requestBody.put("SecurityCredential", securityCredential);
            requestBody.put("CommandID", "BusinessPayment");
            requestBody.put("Amount", loan.getPrincipalAmount().intValue());
            requestBody.put("PartyA", shortcode);
            requestBody.put("PartyB", loan.getCustomer().getPhoneNumber());
            requestBody.put("Remarks", "Loan disbursement - " + loan.getLoanNumber());
            requestBody.put("QueueTimeOutURL", callbackUrl + "/timeout");
            requestBody.put("ResultURL", callbackUrl + "/result");
            requestBody.put("Occasion", "Loan Disbursement");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            String url = apiUrl + "/mpesa/b2c/v1/paymentrequest";
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK && response.getBody() != null) {
                Map<String, Object> responseBody = response.getBody();
                String conversationId = (String) responseBody.get("ConversationID");
                String originatorConversationId = (String) responseBody.get("OriginatorConversationID");

                log.info("M-Pesa disbursement initiated: ConversationID={}, OriginatorConversationID={}",
                        conversationId, originatorConversationId);

                return originatorConversationId;
            }

            throw new RuntimeException("Failed to initiate M-Pesa disbursement");
        } catch (Exception e) {
            log.error("Error disbursing loan via M-Pesa: {}", e.getMessage());
            throw new RuntimeException("M-Pesa disbursement failed", e);
        }
    }

    /**
     * Process M-Pesa payment from customer (C2B)
     * This would be called when customer makes a loan repayment
     */
    public void processPayment(String phoneNumber, String amount, String transactionRef) {
        try {
            String accessToken = getAccessToken();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);
            headers.set("Authorization", "Bearer " + accessToken);

            String timestamp = LocalDateTime.now()
                    .format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
            String password = Base64.getEncoder().encodeToString(
                    (shortcode + passkey + timestamp).getBytes(StandardCharsets.UTF_8)
            );

            Map<String, Object> requestBody = new HashMap<>();
            requestBody.put("BusinessShortCode", shortcode);
            requestBody.put("Password", password);
            requestBody.put("Timestamp", timestamp);
            requestBody.put("TransactionType", "CustomerPayBillOnline");
            requestBody.put("Amount", amount);
            requestBody.put("PartyA", phoneNumber);
            requestBody.put("PartyB", shortcode);
            requestBody.put("PhoneNumber", phoneNumber);
            requestBody.put("CallBackURL", callbackUrl + "/payment");
            requestBody.put("AccountReference", transactionRef);
            requestBody.put("TransactionDesc", "Loan Repayment");

            HttpEntity<Map<String, Object>> entity = new HttpEntity<>(requestBody, headers);

            String url = apiUrl + "/mpesa/stkpush/v1/processrequest";
            ResponseEntity<Map> response = restTemplate.exchange(
                    url, HttpMethod.POST, entity, Map.class
            );

            if (response.getStatusCode() == HttpStatus.OK) {
                log.info("M-Pesa STK Push initiated for phone: {}, amount: {}", phoneNumber, amount);
            }
        } catch (Exception e) {
            log.error("Error processing M-Pesa payment: {}", e.getMessage());
            throw new RuntimeException("M-Pesa payment processing failed", e);
        }
    }

    /**
     * Handle M-Pesa callback
     */
    public void handleCallback(Map<String, Object> callbackData) {
        try {
            log.info("M-Pesa callback received: {}", objectMapper.writeValueAsString(callbackData));

            // Extract and process callback data
            Map<String, Object> body = (Map<String, Object>) callbackData.get("Body");
            Map<String, Object> stkCallback = (Map<String, Object>) body.get("stkCallback");

            String resultCode = String.valueOf(stkCallback.get("ResultCode"));
            String resultDesc = (String) stkCallback.get("ResultDesc");

            if ("0".equals(resultCode)) {
                log.info("M-Pesa transaction successful: {}", resultDesc);
                // Process successful transaction
            } else {
                log.warn("M-Pesa transaction failed: Code={}, Desc={}", resultCode, resultDesc);
            }
        } catch (Exception e) {
            log.error("Error handling M-Pesa callback: {}", e.getMessage());
        }
    }
}
