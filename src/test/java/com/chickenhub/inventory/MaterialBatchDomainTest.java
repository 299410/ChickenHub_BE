package com.chickenhub.inventory;

import com.chickenhub.inventory.material.domain.MaterialBatch;
import com.chickenhub.shared.exception.BaseException;
import com.chickenhub.shared.exception.ErrorCode;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.*;

class MaterialBatchDomainTest {

    @Test
    @DisplayName("OBR-07 & BR-MAT-02: Reserve reduces available without decreasing on_hand; consume deducts both")
    void reserveAndConsumeLifecycle() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        MaterialBatch batch = new MaterialBatch(1L, 10L, "BATCH-01", today, today.plusDays(10), new BigDecimal("100.000"));

        batch.reserve(new BigDecimal("30.000"), today);
        assertThat(batch.getOnHandQuantity()).isEqualByComparingTo("100.000");
        assertThat(batch.getReservedQuantity()).isEqualByComparingTo("30.000");
        assertThat(batch.getAvailableQuantity()).isEqualByComparingTo("70.000");

        batch.consumeReserved(new BigDecimal("30.000"));
        assertThat(batch.getOnHandQuantity()).isEqualByComparingTo("70.000");
        assertThat(batch.getReservedQuantity()).isEqualByComparingTo("0.000");
        assertThat(batch.getAvailableQuantity()).isEqualByComparingTo("70.000");
    }

    @Test
    @DisplayName("Release reservation restores available quantity")
    void releaseRestoresAvailable() {
        LocalDate today = LocalDate.of(2026, 12, 10);
        MaterialBatch batch = new MaterialBatch(1L, 10L, "BATCH-02", today, today.plusDays(5), new BigDecimal("50.000"));

        batch.reserve(new BigDecimal("20.000"), today);
        batch.releaseReserved(new BigDecimal("20.000"));

        assertThat(batch.getOnHandQuantity()).isEqualByComparingTo("50.000");
        assertThat(batch.getReservedQuantity()).isEqualByComparingTo("0.000");
        assertThat(batch.getAvailableQuantity()).isEqualByComparingTo("50.000");
    }

    @Test
    @DisplayName("Cannot reserve expired batch or more than available quantity")
    void guardExpiredAndInsufficientStock() {
        LocalDate received = LocalDate.of(2026, 12, 1);
        LocalDate expiry = LocalDate.of(2026, 12, 5);
        MaterialBatch expiredBatch = new MaterialBatch(1L, 10L, "BATCH-EXP", received, expiry, new BigDecimal("50.000"));

        assertThatThrownBy(() -> expiredBatch.reserve(new BigDecimal("10.000"), LocalDate.of(2026, 12, 10)))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.BATCH_EXPIRED);

        MaterialBatch freshBatch = new MaterialBatch(1L, 10L, "BATCH-OK", received, LocalDate.of(2026, 12, 30), new BigDecimal("15.000"));
        assertThatThrownBy(() -> freshBatch.reserve(new BigDecimal("20.000"), LocalDate.of(2026, 12, 10)))
                .isInstanceOf(BaseException.class)
                .extracting(e -> ((BaseException) e).getErrorCode())
                .isEqualTo(ErrorCode.MATERIAL_INSUFFICIENT_AVAILABLE);
    }
}
