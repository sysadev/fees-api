package com.fees.repository;

import com.fees.entity.Invoice;
import com.fees.entity.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, String> {

    Page<Invoice> findByStudentId(String studentId, Pageable pageable);

    Page<Invoice> findByStatus(InvoiceStatus status, Pageable pageable);

    Page<Invoice> findByStudentIdAndStatus(String studentId, InvoiceStatus status, Pageable pageable);

    List<Invoice> findByStudentId(String studentId);

    List<Invoice> findByIssuedAtBetween(OffsetDateTime from, OffsetDateTime to);

    List<Invoice> findAll();
}
