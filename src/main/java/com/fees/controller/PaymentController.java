package com.fees.controller;

import com.fees.dto.RecordPaymentRequest;
import com.fees.entity.Payment;
import com.fees.service.PaymentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/payments")
@RequiredArgsConstructor
@Tag(name = "Payments", description = "Payment recording (idempotent)")
public class PaymentController {

    private final PaymentService paymentService;

    @GetMapping
    @Operation(summary = "List payments")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String invoiceId,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {

        Page<Payment> result = paymentService.listPayments(studentId, invoiceId, page, limit);
        return ResponseEntity.ok(pagedResponse(result, page, limit));
    }

    @PostMapping
    @Operation(summary = "Record a payment (idempotent)")
    public ResponseEntity<Payment> record(@Valid @RequestBody RecordPaymentRequest req) {
        PaymentService.PaymentResult result = paymentService.recordPayment(req);
        HttpStatus status = result.created() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(status).body(result.payment());
    }

    @GetMapping("/{paymentId}")
    @Operation(summary = "Get a payment by ID")
    public ResponseEntity<Payment> get(@PathVariable String paymentId) {
        return ResponseEntity.ok(paymentService.getPayment(paymentId));
    }

    private Map<String, Object> pagedResponse(Page<?> page, int pageNum, int limit) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("data", page.getContent());
        m.put("total", page.getTotalElements());
        m.put("page", pageNum);
        m.put("limit", limit);
        return m;
    }
}
