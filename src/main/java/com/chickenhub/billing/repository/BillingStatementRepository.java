package com.chickenhub.billing.repository;

import com.chickenhub.billing.domain.BillingStatement;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface BillingStatementRepository extends JpaRepository<BillingStatement, Long> {

    boolean existsByStoreIdAndPeriodStartAndPeriodEnd(Long storeId, LocalDate periodStart, LocalDate periodEnd);

    List<BillingStatement> findByStoreIdOrderByPeriodStartDesc(Long storeId);
}
