package com.chickenhub.shared.util;

import java.math.BigDecimal;
import java.math.RoundingMode;

/**
 * High-precision monetary and quantitative calculation utilities.
 * Enforces NUMERIC(18,2) scale for currency and NUMERIC(18,3) scale for physical quantities.
 */
public final class MoneyUtils {

    public static final int MONEY_SCALE = 2;
    public static final int QUANTITY_SCALE = 3;
    public static final RoundingMode DEFAULT_ROUNDING = RoundingMode.HALF_UP;

    public static final BigDecimal ZERO_MONEY = BigDecimal.ZERO.setScale(MONEY_SCALE, DEFAULT_ROUNDING);
    public static final BigDecimal ZERO_QUANTITY = BigDecimal.ZERO.setScale(QUANTITY_SCALE, DEFAULT_ROUNDING);

    private MoneyUtils() {
        // utility class
    }

    public static BigDecimal roundMoney(BigDecimal amount) {
        if (amount == null) {
            return ZERO_MONEY;
        }
        return amount.setScale(MONEY_SCALE, DEFAULT_ROUNDING);
    }

    public static BigDecimal roundQuantity(BigDecimal quantity) {
        if (quantity == null) {
            return ZERO_QUANTITY;
        }
        return quantity.setScale(QUANTITY_SCALE, DEFAULT_ROUNDING);
    }

    public static BigDecimal multiply(BigDecimal quantity, BigDecimal unitPrice) {
        if (quantity == null || unitPrice == null) {
            return ZERO_MONEY;
        }
        return quantity.multiply(unitPrice).setScale(MONEY_SCALE, DEFAULT_ROUNDING);
    }

    public static boolean isGreaterThanZero(BigDecimal value) {
        return value != null && value.compareTo(BigDecimal.ZERO) > 0;
    }

    public static boolean isZeroOrNegative(BigDecimal value) {
        return value == null || value.compareTo(BigDecimal.ZERO) <= 0;
    }
}
