package com.swp.ckms.repository.projection;

import java.math.BigDecimal;

public interface ExpectedProductProjection {
    Long getProductId();

    String getProductName();

    BigDecimal getTotalQuantity();

    String getUnit();
}
