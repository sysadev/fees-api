package com.fees.service;

import com.fees.dto.CreateStudentRequest;
import com.fees.entity.Invoice;
import com.fees.entity.Student;
import com.fees.exception.NotFoundException;
import com.fees.repository.InvoiceRepository;
import com.fees.repository.StudentRepository;
import com.fees.util.IdGenerator;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.LinkedHashMap;

@Service
@RequiredArgsConstructor
public class StudentService {

    private final StudentRepository studentRepository;
    private final InvoiceRepository invoiceRepository;

    public Page<Student> listStudents(int page, int limit) {
        return studentRepository.findAll(PageRequest.of(page - 1, limit));
    }

    public Student createStudent(CreateStudentRequest req) {
        Student student = Student.builder()
                .id(IdGenerator.generate("stu"))
                .studentNumber(req.getStudentNumber())
                .name(req.getName())
                .email(req.getEmail())
                .program(req.getProgram())
                .build();
        return studentRepository.save(student);
    }

    public Student getStudent(String id) {
        return studentRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Student not found: " + id));
    }

    public Map<String, Object> getBalanceSummary(String studentId) {
        Student student = getStudent(studentId);
        List<Invoice> invoices = invoiceRepository.findByStudentId(studentId);

        BigDecimal totalInvoiced = invoices.stream()
                .map(Invoice::getTotalAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalPaid = invoices.stream()
                .map(Invoice::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal totalBalance = totalInvoiced.subtract(totalPaid);

        LocalDate now = LocalDate.now();
        BigDecimal overdueAmount = invoices.stream()
                .filter(inv -> inv.getDueDate().isBefore(now)
                        && inv.getStatus() != com.fees.entity.InvoiceStatus.PAID
                        && inv.getStatus() != com.fees.entity.InvoiceStatus.CANCELLED)
                .map(inv -> inv.getTotalAmount().subtract(inv.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        long paidCount = invoices.stream()
                .filter(inv -> inv.getStatus() == com.fees.entity.InvoiceStatus.PAID)
                .count();
        long pendingCount = invoices.stream()
                .filter(inv -> inv.getStatus() != com.fees.entity.InvoiceStatus.PAID
                        && inv.getStatus() != com.fees.entity.InvoiceStatus.CANCELLED)
                .count();

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("studentId", student.getId());
        result.put("studentName", student.getName());
        result.put("totalInvoiced", totalInvoiced.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("totalPaid", totalPaid.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("totalBalance", totalBalance.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("overdueAmount", overdueAmount.setScale(2, java.math.RoundingMode.HALF_UP));
        result.put("invoiceCount", invoices.size());
        result.put("paidInvoiceCount", paidCount);
        result.put("pendingInvoiceCount", pendingCount);
        return result;
    }
}
