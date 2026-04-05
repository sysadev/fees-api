package com.fees.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fees.dto.GatewayWebhookPayload;
import com.fees.service.WebhookService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/webhooks")
@RequiredArgsConstructor
@Tag(name = "Webhooks", description = "Gateway webhook simulation with HMAC-SHA256 signature verification")
public class WebhookController {

    private final WebhookService webhookService;
    private final ObjectMapper objectMapper;
    private final Validator validator;

    @PostMapping(value = "/payment-gateway", consumes = "application/json")
    @Operation(summary = "Simulate a payment gateway webhook",
               description = "Validates X-Webhook-Signature HMAC-SHA256 header against the raw request body before processing")
    public ResponseEntity<Map<String, Object>> handleGatewayWebhook(
            @RequestHeader(value = "X-Webhook-Signature", required = false) String signature,
            @RequestBody String rawBody) throws Exception {

        // Verify HMAC against the raw bytes — BEFORE deserialization
        webhookService.verifySignature(rawBody, signature);

        // Deserialize and validate
        GatewayWebhookPayload payload = objectMapper.readValue(rawBody, GatewayWebhookPayload.class);
        Set<ConstraintViolation<GatewayWebhookPayload>> violations = validator.validate(payload);
        if (!violations.isEmpty()) {
            Map<String, Object> errors = new LinkedHashMap<>();
            errors.put("error", "ValidationError");
            errors.put("message", "Request validation failed");
            Map<String, String> details = violations.stream()
                    .collect(Collectors.toMap(
                            v -> v.getPropertyPath().toString(),
                            ConstraintViolation::getMessage,
                            (a, b) -> a));
            errors.put("details", details);
            return ResponseEntity.unprocessableEntity().body(errors);
        }

        Map<String, Object> result = webhookService.processWebhook(payload);
        return ResponseEntity.ok(result);
    }
}
