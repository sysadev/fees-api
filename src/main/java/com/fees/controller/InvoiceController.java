package com.fees.controller;

import com.fees.dto.CreateInvoiceRequest;
import com.fees.entity.Invoice;
import com.fees.service.InvoiceService;
import com.fees.service.ReceiptService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/invoices")
@RequiredArgsConstructor
@Tag(name = "Invoices", description = "Invoice management")
public class InvoiceController {

    private final InvoiceService invoiceService;
    private final ReceiptService receiptService;

    @GetMapping
    @Operation(summary = "List invoices")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(required = false) String studentId,
            @RequestParam(required = false) String status,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "20") int limit) {

        Page<Invoice> result = invoiceService.listInvoices(studentId, status, page, limit);
        return ResponseEntity.ok(pagedResponse(result, page, limit));
    }

    @PostMapping
    @Operation(summary = "Create an invoice")
    public ResponseEntity<Invoice> create(@Valid @RequestBody CreateInvoiceRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(invoiceService.createInvoice(req));
    }

    @GetMapping("/{invoiceId}")
    @Operation(summary = "Get an invoice by ID")
    public ResponseEntity<Invoice> get(@PathVariable String invoiceId) {
        return ResponseEntity.ok(invoiceService.getInvoice(invoiceId));
    }

    @GetMapping("/{invoiceId}/receipt")
    @Operation(summary = "Download invoice receipt as PDF")
    public ResponseEntity<byte[]> receipt(@PathVariable String invoiceId) throws Exception {
        byte[] pdf = receiptService.generatePdf(invoiceId);
        Invoice invoice = invoiceService.getInvoice(invoiceId);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_PDF);
        headers.setContentDispositionFormData("attachment",
                "receipt-" + invoice.getInvoiceNumber() + ".pdf");
        headers.setContentLength(pdf.length);

        return new ResponseEntity<>(pdf, headers, HttpStatus.OK);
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
