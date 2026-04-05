package com.fees.service;

import com.fees.dto.RecordPaymentRequest;
import com.fees.entity.*;
import com.fees.exception.*;
import com.fees.repository.*;
import com.fees.util.ChecksumUtil;
import com.fees.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Service
@RequiredArgsConstructor
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final InvoiceRepository invoiceRepository;
    private final AnomalyRepository anomalyRepository;

    public Page<Payment> listPayments(String studentId, String invoiceId, int page, int limit) {
        PageRequest pr = PageRequest.of(page - 1, limit);
        if (studentId != null && invoiceId != null) {
            return paymentRepository.findByStudentIdAndInvoiceId(studentId, invoiceId, pr);
        } else if (studentId != null) {
            return paymentRepository.findByStudentId(studentId, pr);
        } else if (invoiceId != null) {
            return paymentRepository.findByInvoiceId(invoiceId, pr);
        } else {
            return paymentRepository.findAll(pr);
        }
    }

    @Transactional
    public PaymentResult recordPayment(RecordPaymentRequest req) {
        // Idempotency check — return existing payment without error
        return paymentRepository.findByIdempotencyKey(req.getIdempotencyKey())
                .map(p -> new PaymentResult(p, false))
                .orElseGet(() -> processNewPayment(req));
    }

    private PaymentResult processNewPayment(RecordPaymentRequest req) {
        // Duplicate reference check
        if (paymentRepository.findByReference(req.getReference()).isPresent()) {
            recordAnomaly(AnomalyType.DUPLICATE_REFERENCE, null, req.getInvoiceId(),
                    "Duplicate payment reference \"" + req.getReference() + "\" detected",
                    "A payment with this reference already exists. This may indicate a double-charge " +
                    "or data entry error. Review both transactions before proceeding.");
            throw new DuplicateReferenceException(
                    "Payment reference \"" + req.getReference() + "\" already exists");
        }

        Invoice invoice = invoiceRepository.findById(req.getInvoiceId())
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + req.getInvoiceId()));

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw new InvalidOperationException("Cannot pay a cancelled invoice");
        }

        BigDecimal newPaidAmount = invoice.getPaidAmount().add(req.getAmount());
        int cmp = newPaidAmount.compareTo(invoice.getTotalAmount());

        // Overpayment detection
        if (cmp > 0) {
            recordAnomaly(AnomalyType.OVERPAYMENT, invoice.getStudentId(), invoice.getId(),
                    "Overpayment on invoice " + invoice.getInvoiceNumber() +
                    ": paid " + newPaidAmount + " of " + invoice.getTotalAmount(),
                    "The total payments exceed the invoice amount. This may indicate a duplicate " +
                    "payment or data entry error. Excess funds should be refunded or credited.");
        }

        InvoiceStatus newStatus = cmp >= 0 ? InvoiceStatus.PAID : InvoiceStatus.PARTIALLY_PAID;

        String checksum = ChecksumUtil.sha256(
                req.getInvoiceId() + ":" + req.getAmount() + ":" + req.getReference());

        Payment payment = Payment.builder()
                .id(IdGenerator.generate("pay"))
                .invoiceId(req.getInvoiceId())
                .studentId(invoice.getStudentId())
                .amount(req.getAmount())
                .reference(req.getReference())
                .idempotencyKey(req.getIdempotencyKey())
                .method(req.getMethod())
                .checksum(checksum)
                .paidAt(req.getPaidAt() != null ? req.getPaidAt() : OffsetDateTime.now())
                .build();

        payment = paymentRepository.save(payment);

        // Update invoice
        invoice.setPaidAmount(newPaidAmount);
        invoice.setStatus(newStatus);
        invoiceRepository.save(invoice);

        // Negative balance detection
        BigDecimal balance = invoice.getTotalAmount().subtract(newPaidAmount);
        if (balance.compareTo(BigDecimal.ZERO) < 0) {
            recordAnomaly(AnomalyType.NEGATIVE_BALANCE, invoice.getStudentId(), invoice.getId(),
                    "Negative balance on invoice " + invoice.getInvoiceNumber() +
                    ": balance is " + balance,
                    "The balance due is negative, meaning the student has paid more than the invoice " +
                    "amount. Refund the excess or apply it as a credit.");
        }

        return new PaymentResult(payment, true);
    }

    public Payment getPayment(String id) {
        return paymentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Payment not found: " + id));
    }

    private void recordAnomaly(AnomalyType type, String studentId, String invoiceId,
                                String description, String explanation) {
        Anomaly anomaly = Anomaly.builder()
                .id(IdGenerator.generate("anom"))
                .type(type)
                .studentId(studentId)
                .invoiceId(invoiceId)
                .description(description)
                .explanation(explanation)
                .build();
        anomalyRepository.save(anomaly);
    }

    public record PaymentResult(Payment payment, boolean created) {}
}
