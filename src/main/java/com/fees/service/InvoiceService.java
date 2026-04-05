package com.fees.service;

import com.fees.dto.CreateInvoiceRequest;
import com.fees.entity.*;
import com.fees.exception.NotFoundException;
import com.fees.repository.InvoiceRepository;
import com.fees.repository.StudentRepository;
import com.fees.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class InvoiceService {

    private final InvoiceRepository invoiceRepository;
    private final StudentRepository studentRepository;

    public Page<Invoice> listInvoices(String studentId, String status, int page, int limit) {
        PageRequest pr = PageRequest.of(page - 1, limit);
        InvoiceStatus invoiceStatus = parseStatus(status);

        if (studentId != null && invoiceStatus != null) {
            return invoiceRepository.findByStudentIdAndStatus(studentId, invoiceStatus, pr);
        } else if (studentId != null) {
            return invoiceRepository.findByStudentId(studentId, pr);
        } else if (invoiceStatus != null) {
            return invoiceRepository.findByStatus(invoiceStatus, pr);
        } else {
            return invoiceRepository.findAll(pr);
        }
    }

    public Invoice createInvoice(CreateInvoiceRequest req) {
        if (!studentRepository.existsById(req.getStudentId())) {
            throw new NotFoundException("Student not found: " + req.getStudentId());
        }

        List<LineItem> lineItems = req.getLineItems().stream()
                .map(li -> LineItem.builder()
                        .description(li.getDescription())
                        .amount(li.getAmount())
                        .build())
                .collect(Collectors.toList());

        BigDecimal total = lineItems.stream()
                .map(LineItem::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        Invoice invoice = Invoice.builder()
                .id(IdGenerator.generate("inv"))
                .invoiceNumber(IdGenerator.invoiceNumber())
                .studentId(req.getStudentId())
                .lineItems(lineItems)
                .totalAmount(total)
                .paidAmount(BigDecimal.ZERO)
                .status(InvoiceStatus.ISSUED)
                .dueDate(req.getDueDate())
                .build();

        return invoiceRepository.save(invoice);
    }

    public Invoice getInvoice(String id) {
        return invoiceRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + id));
    }

    private InvoiceStatus parseStatus(String status) {
        if (status == null || status.isBlank()) return null;
        try {
            return InvoiceStatus.valueOf(status.toUpperCase());
        } catch (IllegalArgumentException e) {
            return null;
        }
    }
}
