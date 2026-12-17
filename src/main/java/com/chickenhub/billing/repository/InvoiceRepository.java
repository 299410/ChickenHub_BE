package com.chickenhub.billing.repository;

import com.chickenhub.billing.domain.Invoice;
import com.chickenhub.billing.domain.InvoiceStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface InvoiceRepository extends JpaRepository<Invoice, Long> {

    boolean existsByReceivingId(Long receivingId);

    Optional<Invoice> findByReceivingId(Long receivingId);

    Page<Invoice> findByStoreId(Long storeId, Pageable pageable);

    Page<Invoice> findByStoreIdAndStatus(Long storeId, InvoiceStatus status, Pageable pageable);

    Page<Invoice> findByStatus(InvoiceStatus status, Pageable pageable);

    List<Invoice> findByStoreIdAndInvoiceDateBetweenAndBillingStatementIdIsNull(
            Long storeId, LocalDate start, LocalDate end);

    List<Invoice> findByBillingStatementId(Long billingStatementId);
}
