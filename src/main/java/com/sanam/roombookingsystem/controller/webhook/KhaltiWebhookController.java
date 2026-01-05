package com.sanam.roombookingsystem.controller.webhook;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sanam.roombookingsystem.service.paymentservice.PaymentService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/webhooks/khalti")
@RequiredArgsConstructor
public class KhaltiWebhookController {

    private final PaymentService paymentService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    @PostMapping
    public ResponseEntity<Void> handleWebhook(@RequestBody String payload) {
        try {
            JsonNode root = objectMapper.readTree(payload);

            // Khalti sends pidx in different places — try all
            String pidx = null;

            // Format 1: data.pidx
            JsonNode dataNode = root.path("data");
            if (dataNode.has("pidx")) {
                pidx = dataNode.path("pidx").asText();
            }

            // Format 2: direct pidx
            if (pidx == null && root.has("pidx")) {
                pidx = root.path("pidx").asText();
            }

            // Format 3: event.data.pidx
            if (pidx == null && root.has("event")) {
                JsonNode eventData = root.path("event").path("data");
                if (eventData.has("pidx")) {
                    pidx = eventData.path("pidx").asText();
                }
            }

            if (pidx != null && !pidx.isBlank()) {
                System.out.println("WEBHOOK RECEIVED: pidx = " + pidx);
                paymentService.verifyAndUpdatePayment(pidx);
            } else {
                System.out.println("WEBHOOK: No pidx found in payload: " + payload);
            }

        } catch (Exception e) {
            e.printStackTrace(); // Log error
        }

        return ResponseEntity.ok().build(); // Always 200
    }
}