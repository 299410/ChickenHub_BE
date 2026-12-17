package com.chickenhub.payment.repository;

import com.chickenhub.payment.domain.Payment;
import com.chickenhub.payment.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;

@Repository
public interface PaymentRepository extends JpaRepository<Payment, Long> {

    boolean existsByTransactionReference(String transactionReference);

    List<Payment> findByInvoiceIdOrderByPaidAtDesc(Long invoiceId);

    @Query("""
            SELECT COALESCE(SUM(p.amount), 0)
            FROM Payment p
            WHERE p.invoiceId = :invoiceId
              AND p.status = :confirmedStatus
            """)
    BigDecimal sumConfirmedAmountByInvoiceId(
            @Param("invoiceId") Long invoiceId,
            @Param("confirmedStatus") PaymentStatus confirmedStatus);
}
