package com.chickenhub.billing.repository;

import com.chickenhub.billing.domain.BillingAdjustment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BillingAdjustmentRepository extends JpaRepository<BillingAdjustment, Long> {
    List<BillingAdjustment> findByInvoiceIdOrderByCreatedAtDesc(Long invoiceId);
}
