package com.chickenhub.shared;

import com.chickenhub.shared.util.MoneyUtils;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.junit.jupiter.api.Assertions.*;

class MoneyUtilsTest {

    @Test
    @DisplayName("Làm tròn tiền tệ NUMERIC(18,2) theo chuẩn HALF_UP")
    void testRoundMoney() {
        BigDecimal amount = new BigDecimal("125000.556");
        BigDecimal rounded = MoneyUtils.roundMoney(amount);

        assertEquals(new BigDecimal("125000.56"), rounded);
        assertEquals(2, rounded.scale());
    }

    @Test
    @DisplayName("Làm tròn số lượng NUMERIC(18,3) theo chuẩn HALF_UP")
    void testRoundQuantity() {
        BigDecimal qty = new BigDecimal("10.1234");
        BigDecimal rounded = MoneyUtils.roundQuantity(qty);

        assertEquals(new BigDecimal("10.123"), rounded);
        assertEquals(3, rounded.scale());
    }

    @Test
    @DisplayName("Nhân số lượng với đơn giá cho ra tiền tệ chính xác không lệch float")
    void testMultiply() {
        BigDecimal quantity = new BigDecimal("15.500");
        BigDecimal unitPrice = new BigDecimal("85000.00");

        BigDecimal total = MoneyUtils.multiply(quantity, unitPrice);

        assertEquals(new BigDecimal("1317500.00"), total);
        assertEquals(2, total.scale());
    }

    @Test
    @DisplayName("Kiểm tra giá trị null trả về 0 an toàn không ném NullPointerException")
    void testNullSafe() {
        assertEquals(MoneyUtils.ZERO_MONEY, MoneyUtils.roundMoney(null));
        assertEquals(MoneyUtils.ZERO_QUANTITY, MoneyUtils.roundQuantity(null));
        assertEquals(MoneyUtils.ZERO_MONEY, MoneyUtils.multiply(null, new BigDecimal("1000")));
    }
}
