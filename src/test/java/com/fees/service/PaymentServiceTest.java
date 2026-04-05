package com.fees.service;

import com.fees.dto.RecordPaymentRequest;
import com.fees.entity.*;
import com.fees.exception.DuplicateReferenceException;
import com.fees.exception.InvalidOperationException;
import com.fees.repository.*;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.*;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.util.*;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class PaymentServiceTest {

    @Mock private PaymentRepository paymentRepository;
    @Mock private InvoiceRepository invoiceRepository;
    @Mock private AnomalyRepository anomalyRepository;

    @InjectMocks private PaymentService paymentService;

    private Invoice sampleInvoice;

    @BeforeEach
    void setUp() {
        sampleInvoice = Invoice.builder()
                .id("inv_abc")
                .invoiceNumber("INV-2025-00001")
                .studentId("stu_abc")
                .totalAmount(new BigDecimal("1000.00"))
                .paidAmount(BigDecimal.ZERO)
                .status(InvoiceStatus.ISSUED)
                .dueDate(java.time.LocalDate.now().plusDays(30))
                .build();
    }

    @Test
    @DisplayName("Idempotent: returns existing payment on duplicate idempotency key")
    void idempotentPayment() {
        Payment existing = Payment.builder()
                .id("pay_existing")
                .idempotencyKey("idem-key-1")
                .amount(new BigDecimal("500.00"))
                .build();

        when(paymentRepository.findByIdempotencyKey("idem-key-1"))
                .thenReturn(Optional.of(existing));

        RecordPaymentRequest req = new RecordPaymentRequest(
                "inv_abc", new BigDecimal("500.00"), "REF-001",
                "idem-key-1", PaymentMethod.CASH, null);

        PaymentService.PaymentResult result = paymentService.recordPayment(req);

        assertThat(result.payment().getId()).isEqualTo("pay_existing");
        assertThat(result.created()).isFalse();
        verify(invoiceRepository, never()).findById(any());
    }

    @Test
    @DisplayName("Duplicate reference raises DuplicateReferenceException and records anomaly")
    void duplicateReference() {
        when(paymentRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByReference("REF-DUP")).thenReturn(
                Optional.of(Payment.builder().id("pay_other").build()));

        RecordPaymentRequest req = new RecordPaymentRequest(
                "inv_abc", new BigDecimal("100.00"), "REF-DUP",
                "new-idem-key", PaymentMethod.CARD, null);

        assertThatThrownBy(() -> paymentService.recordPayment(req))
                .isInstanceOf(DuplicateReferenceException.class)
                .hasMessageContaining("REF-DUP");

        verify(anomalyRepository).save(argThat(a -> a.getType() == AnomalyType.DUPLICATE_REFERENCE));
    }

    @Test
    @DisplayName("Cannot pay a cancelled invoice")
    void cancelledInvoice() {
        sampleInvoice.setStatus(InvoiceStatus.CANCELLED);

        when(paymentRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByReference(any())).thenReturn(Optional.empty());
        when(invoiceRepository.findById("inv_abc")).thenReturn(Optional.of(sampleInvoice));

        RecordPaymentRequest req = new RecordPaymentRequest(
                "inv_abc", new BigDecimal("500.00"), "REF-002",
                "idem-002", PaymentMethod.CASH, null);

        assertThatThrownBy(() -> paymentService.recordPayment(req))
                .isInstanceOf(InvalidOperationException.class)
                .hasMessageContaining("cancelled");
    }

    @Test
    @DisplayName("Full payment sets invoice status to PAID")
    void fullPaymentMarksPaid() {
        when(paymentRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByReference(any())).thenReturn(Optional.empty());
        when(invoiceRepository.findById("inv_abc")).thenReturn(Optional.of(sampleInvoice));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RecordPaymentRequest req = new RecordPaymentRequest(
                "inv_abc", new BigDecimal("1000.00"), "REF-FULL",
                "idem-full", PaymentMethod.BANK_TRANSFER, null);

        PaymentService.PaymentResult result = paymentService.recordPayment(req);

        assertThat(result.created()).isTrue();
        assertThat(sampleInvoice.getStatus()).isEqualTo(InvoiceStatus.PAID);
    }

    @Test
    @DisplayName("Overpayment records anomaly but still processes payment")
    void overpaymentFlagged() {
        when(paymentRepository.findByIdempotencyKey(any())).thenReturn(Optional.empty());
        when(paymentRepository.findByReference(any())).thenReturn(Optional.empty());
        when(invoiceRepository.findById("inv_abc")).thenReturn(Optional.of(sampleInvoice));
        when(paymentRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));
        when(invoiceRepository.save(any())).thenAnswer(inv -> inv.getArgument(0));

        RecordPaymentRequest req = new RecordPaymentRequest(
                "inv_abc", new BigDecimal("1500.00"), "REF-OVER",
                "idem-over", PaymentMethod.MOBILE_MONEY, null);

        PaymentService.PaymentResult result = paymentService.recordPayment(req);

        assertThat(result.created()).isTrue();
        verify(anomalyRepository, atLeastOnce()).save(
                argThat(a -> a.getType() == AnomalyType.OVERPAYMENT));
    }
}
