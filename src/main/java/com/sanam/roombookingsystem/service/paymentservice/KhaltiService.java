package com.sanam.roombookingsystem.service.paymentservice;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sanam.roombookingsystem.dto.payment.PaymentRequest;
import com.sanam.roombookingsystem.dto.payment.PaymentResponse;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestTemplate;
import com.fasterxml.jackson.databind.JsonNode;

import java.math.BigDecimal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
@RequiredArgsConstructor
public class KhaltiService {

    private final RestTemplate restTemplate;
    private final ObjectMapper objectMapper;

    @Value("${khalti.secret-key}")
    private String secretKey;

    @Value("${khalti.base-url}")
    private String baseUrl;

    private static final String INITIATE_PATH = "/api/v2/epayment/initiate/";
    private static final String LOOKUP_PATH = "/api/v2/epayment/lookup/";

    public PaymentResponse initiatePayment(PaymentRequest request) throws InterruptedException {

        // ---------- VALIDATION ----------
        if (request.getAmount() == null || request.getAmount().compareTo(BigDecimal.ONE) < 0) {
            throw new IllegalArgumentException("Amount must be at least NPR 1");
        }
        if (request.getPurchaseOrderId() == null || request.getPurchaseOrderId().isBlank()) {
            throw new IllegalArgumentException("purchase_order_id is required");
        }
        if (request.getPurchaseOrderName() == null || request.getPurchaseOrderName().isBlank()) {
            throw new IllegalArgumentException("purchase_order_name is required");
        }
        if (request.getReturnUrl() == null || !request.getReturnUrl().startsWith("https://")) {
            throw new IllegalArgumentException("Valid HTTPS return_url is required");
        }

        // ---------- HEADERS ----------
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "key " + secretKey);

        // ---------- BODY ----------
        long amountInPaisa = request.getAmount()
                .multiply(BigDecimal.valueOf(100))
                .longValueExact();

        String listingTypeName = Optional.ofNullable(request.getListingType())
                .map(String::toUpperCase)
                .filter(type -> type.equals("NORMAL") || type.equals("PREMIUM"))
                .orElse("NORMAL");

        Map<String, Object> body = Map.of(
                "return_url", request.getReturnUrl(),
                "website_url", request.getWebsiteUrl() != null ? request.getWebsiteUrl() : "https://staynepal.com.np",
                "amount", amountInPaisa,
                "purchase_order_id", request.getPurchaseOrderId(),
                "purchase_order_name", request.getPurchaseOrderName(),
                "customer_info", Map.of(
                        "name", request.getCustomerName() != null ? request.getCustomerName() : "Customer",
                        "email", request.getCustomerEmail() != null ? request.getCustomerEmail() : "customer@example.com",
                        "phone", request.getCustomerPhone() != null ? request.getCustomerPhone() : "9800000000"
                ),
                "amount_breakdown", List.of(
                        Map.of("label", listingTypeName + " Listing Fee", "amount", amountInPaisa)
                ),
                "product_details", List.of(
                        Map.of(
                                "identity", request.getPurchaseOrderId(),
                                "name", request.getPurchaseOrderName(),
                                "total_price", amountInPaisa,
                                "quantity", 1,
                                "unit_price", amountInPaisa
                        )
                )
        );

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        // ---------- CALL KHALTI WITH RETRY ----------
        int maxRetries = 3;
        int retryDelayMs = 2000;

        for (int attempt = 1; attempt <= maxRetries; attempt++) {
            try {
                ResponseEntity<String> response = restTemplate.postForEntity(
                        baseUrl + INITIATE_PATH, entity, String.class
                );

                JsonNode node = objectMapper.readTree(response.getBody());

                if (node == null || !node.hasNonNull("pidx")) {
                    throw new IllegalStateException("Khalti response missing pidx: " + response.getBody());
                }

                return PaymentResponse.builder()
                        .pidx(node.get("pidx").asText())
                        .paymentUrl(node.get("payment_url").asText())
                        .status("INITIATED")
                        .message("Redirect user to Khalti payment page")
                        .build();

            } catch (HttpClientErrorException | HttpServerErrorException ex) {
                System.err.println("Khalti INITIATE FAILED (attempt " + attempt + ")");
                System.err.println("Status: " + ex.getStatusCode());
                System.err.println("Response: " + ex.getResponseBodyAsString());

                if (attempt == maxRetries) {
                    throw new IllegalStateException(
                            "Payment gateway error after " + maxRetries + " attempts: " + ex.getStatusCode()
                    );
                }

                System.err.println("Retrying in " + retryDelayMs + "ms...");
                Thread.sleep(retryDelayMs);
            } catch (Exception ex) {
                throw new IllegalStateException("Failed to process Khalti response: " + ex.getMessage(), ex);
            }
        }

        // Unreachable, but keeps compiler happy
        throw new IllegalStateException("Unexpected error in payment initiation");
    }

    public boolean verifyPayment(String pidx) {

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "key " + secretKey);

        HttpEntity<Map<String, String>> entity = new HttpEntity<>(Map.of("pidx", pidx), headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(baseUrl + LOOKUP_PATH, entity, String.class);

            JsonNode node = objectMapper.readTree(response.getBody());
            return node != null && "Completed".equalsIgnoreCase(node.path("status").asText());

        } catch (HttpClientErrorException ex) {
            System.err.println("Khalti LOOKUP FAILED");
            System.err.println(ex.getResponseBodyAsString());
            return false;
        } catch (Exception ex) {
            System.err.println("Failed to parse Khalti lookup: " + ex.getMessage());
            return false;
        }
    }

    public boolean initiateRefund(String pidx, Long amountInPaisa, String mobile) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set("Authorization", "key " + secretKey);

        Map<String, Object> body = new HashMap<>();
        body.put("pidx", pidx);
        if (amountInPaisa != null) {
            body.put("amount", amountInPaisa);
            body.put("mobile", mobile); // required for partial
        }

        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(body, headers);

        try {
            ResponseEntity<String> response = restTemplate.postForEntity(
                    baseUrl + "/api/v2/refund/", entity, String.class);

            JsonNode node = objectMapper.readTree(response.getBody());
            return node.has("status") && "Complete".equalsIgnoreCase(node.get("status").asText());
        } catch (Exception e) {
            System.err.println("Khalti refund failed for pidx: "+pidx + e);
            return false;
        }
    }
}
