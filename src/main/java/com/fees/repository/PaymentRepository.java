package com.fees.repository;

import com.fees.entity.Payment;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, String> {

    Optional<Payment> findByIdempotencyKey(String idempotencyKey);

    Optional<Payment> findByReference(String reference);

    Page<Payment> findByStudentId(String studentId, Pageable pageable);

    Page<Payment> findByInvoiceId(String invoiceId, Pageable pageable);

    Page<Payment> findByStudentIdAndInvoiceId(String studentId, String invoiceId, Pageable pageable);

    List<Payment> findByPaidAtBetween(OffsetDateTime from, OffsetDateTime to);

    List<Payment> findByInvoiceId(String invoiceId);
}
