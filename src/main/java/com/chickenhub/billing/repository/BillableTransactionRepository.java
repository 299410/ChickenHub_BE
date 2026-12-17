package com.chickenhub.billing.repository;

import com.chickenhub.billing.domain.BillableTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface BillableTransactionRepository extends JpaRepository<BillableTransaction, Long> {

    List<BillableTransaction> findByReceivingIdAndInvoiceIdIsNull(Long receivingId);

    List<BillableTransaction> findByStoreIdOrderByCreatedAtDesc(Long storeId);

    List<BillableTransaction> findByInvoiceId(Long invoiceId);
}
