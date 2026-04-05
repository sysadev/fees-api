package com.fees.service;

import com.fees.config.AppConfig;
import com.fees.dto.GatewayWebhookPayload;
import com.fees.entity.*;
import com.fees.exception.InvalidSignatureException;
import com.fees.exception.InvalidOperationException;
import com.fees.exception.NotFoundException;
import com.fees.repository.*;
import com.fees.util.ChecksumUtil;
import com.fees.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

@Service
@RequiredArgsConstructor
public class WebhookService {

    private final AppConfig appConfig;
    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;

    public void verifySignature(String payload, String signature) {
        if (signature == null || signature.isBlank()) {
            throw new InvalidSignatureException("X-Webhook-Signature header is missing");
        }
        String expected = ChecksumUtil.hmacSha256(appConfig.getWebhookSecret(), payload);
        if (!expected.equals(signature)) {
            throw new InvalidSignatureException("Invalid webhook signature");
        }
    }

    @Transactional
    public Map<String, Object> processWebhook(GatewayWebhookPayload payload) {
        String event = payload.getEvent();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("received", true);
        result.put("event", event);

        if ("payment.failed".equals(event)) {
            result.put("message", "Payment failure noted, no action taken");
            return result;
        }

        if ("payment.reversed".equals(event)) {
            result.put("message", "Payment reversal noted — manual review required");
            return result;
        }

        if ("payment.success".equals(event)) {
            Invoice invoice = invoiceRepository.findById(payload.getInvoiceId())
                    .orElseThrow(() -> new InvalidOperationException(
                            "Invoice not found: " + payload.getInvoiceId()));

            // Idempotency
            return paymentRepository.findByReference(payload.getGatewayReference())
                    .map(existing -> {
                        result.put("paymentId", existing.getId());
                        result.put("message", "Payment already recorded (idempotent)");
                        return result;
                    })
                    .orElseGet(() -> {
                        BigDecimal newPaid = invoice.getPaidAmount().add(payload.getAmount());
                        InvoiceStatus newStatus = newPaid.compareTo(invoice.getTotalAmount()) >= 0
                                ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;

                        String checksum = ChecksumUtil.hmacSha256(
                                appConfig.getWebhookSecret(),
                                payload.getInvoiceId() + ":" + payload.getAmount() + ":" + payload.getGatewayReference())
                                .substring(0, 16);

                        Payment payment = Payment.builder()
                                .id(IdGenerator.generate("pay"))
                                .invoiceId(invoice.getId())
                                .studentId(invoice.getStudentId())
                                .amount(payload.getAmount())
                                .reference(payload.getGatewayReference())
                                .idempotencyKey("gateway:" + payload.getGatewayReference())
                                .method(PaymentMethod.CARD)
                                .checksum(checksum)
                                .paidAt(payload.getTimestamp())
                                .build();

                        payment = paymentRepository.save(payment);
                        invoice.setPaidAmount(newPaid);
                        invoice.setStatus(newStatus);
                        invoiceRepository.save(invoice);

                        result.put("paymentId", payment.getId());
                        result.put("message", "Payment of " + payload.getAmount() +
                                " recorded for invoice " + invoice.getInvoiceNumber());
                        return result;
                    });
        }

        result.put("message", "Event received");
        return result;
    }
}
