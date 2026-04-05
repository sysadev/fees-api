package com.fees.service;

import com.fees.entity.*;
import com.fees.exception.NotFoundException;
import com.fees.repository.*;
import com.openhtmltopdf.pdfboxout.PdfRendererBuilder;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ReceiptService {

    private final InvoiceRepository invoiceRepository;
    private final StudentRepository studentRepository;
    private final PaymentRepository paymentRepository;
    private final TemplateEngine templateEngine;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy");
    private static final DateTimeFormatter DT_FMT = DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm");

    public byte[] generatePdf(String invoiceId) throws Exception {
        Invoice invoice = invoiceRepository.findById(invoiceId)
                .orElseThrow(() -> new NotFoundException("Invoice not found: " + invoiceId));

        Student student = studentRepository.findById(invoice.getStudentId())
                .orElseThrow(() -> new NotFoundException("Student not found for invoice"));

        List<Payment> payments = paymentRepository.findByInvoiceId(invoice.getId());

        BigDecimal balance = invoice.getTotalAmount().subtract(invoice.getPaidAmount());

        Context ctx = new Context();
        ctx.setVariable("invoice", invoice);
        ctx.setVariable("student", student);
        ctx.setVariable("payments", payments);
        ctx.setVariable("balance", balance.setScale(2, RoundingMode.HALF_UP));
        ctx.setVariable("issuedAt", invoice.getIssuedAt().format(DATE_FMT));
        ctx.setVariable("generatedAt", java.time.OffsetDateTime.now().format(DT_FMT));
        ctx.setVariable("isOverdue", invoice.getDueDate().isBefore(java.time.LocalDate.now())
                && invoice.getStatus() != InvoiceStatus.PAID
                && invoice.getStatus() != InvoiceStatus.CANCELLED);

        String html = templateEngine.process("receipt", ctx);

        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        PdfRendererBuilder builder = new PdfRendererBuilder();
        builder.useFastMode();
        builder.withHtmlContent(html, null);
        builder.toStream(baos);
        builder.run();

        return baos.toByteArray();
    }
}
