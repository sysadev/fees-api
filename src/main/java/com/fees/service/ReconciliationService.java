package com.fees.service;

import com.fees.entity.Invoice;
import com.fees.entity.InvoiceStatus;
import com.fees.entity.Payment;
import com.fees.repository.AnomalyRepository;
import com.fees.repository.InvoiceRepository;
import com.fees.repository.PaymentRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.ZoneOffset;
import java.util.*;

@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final InvoiceRepository invoiceRepository;
    private final PaymentRepository paymentRepository;
    private final AnomalyRepository anomalyRepository;

    public Map<String, Object> getReport(String fromStr, String toStr) {
        OffsetDateTime from = fromStr != null
                ? LocalDate.parse(fromStr).atStartOfDay().atOffset(ZoneOffset.UTC)
                : null;
        OffsetDateTime to = toStr != null
                ? LocalDate.parse(toStr).atTime(23, 59, 59).atOffset(ZoneOffset.UTC)
                : null;

        List<Invoice> invoices = getInvoices(from, to);
        List<Payment> payments = getPayments(from, to);

        BigDecimal totalInvoiced = invoices.stream()
                .map(Invoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalCollected = payments.stream()
                .map(Payment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalOutstanding = invoices.stream()
                .filter(inv -> inv.getStatus() != InvoiceStatus.PAID
                        && inv.getStatus() != InvoiceStatus.CANCELLED)
                .map(inv -> inv.getTotalAmount().subtract(inv.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        // Group by payment method
        Map<String, BigDecimal[]> methodMap = new LinkedHashMap<>();
        for (Payment p : payments) {
            String method = p.getMethod().name().toLowerCase();
            methodMap.computeIfAbsent(method, k -> new BigDecimal[]{BigDecimal.ZERO, BigDecimal.ZERO});
            methodMap.get(method)[0] = methodMap.get(method)[0].add(BigDecimal.ONE);
            methodMap.get(method)[1] = methodMap.get(method)[1].add(p.getAmount());
        }

        List<Map<String, Object>> byMethod = new ArrayList<>();
        for (Map.Entry<String, BigDecimal[]> entry : methodMap.entrySet()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("method", entry.getKey());
            m.put("count", entry.getValue()[0].intValue());
            m.put("total", entry.getValue()[1].setScale(2, RoundingMode.HALF_UP));
            byMethod.add(m);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("from", fromStr);
        result.put("to", toStr);
        result.put("totalInvoiced", totalInvoiced.setScale(2, RoundingMode.HALF_UP));
        result.put("totalCollected", totalCollected.setScale(2, RoundingMode.HALF_UP));
        result.put("totalOutstanding", totalOutstanding.setScale(2, RoundingMode.HALF_UP));
        result.put("paymentCount", payments.size());
        result.put("invoiceCount", invoices.size());
        result.put("byMethod", byMethod);
        result.put("anomalyCount", anomalyRepository.count());
        return result;
    }

    private List<Invoice> getInvoices(OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null) return invoiceRepository.findByIssuedAtBetween(from, to);
        return invoiceRepository.findAll();
    }

    private List<Payment> getPayments(OffsetDateTime from, OffsetDateTime to) {
        if (from != null && to != null) return paymentRepository.findByPaidAtBetween(from, to);
        return paymentRepository.findAll();
    }
}
