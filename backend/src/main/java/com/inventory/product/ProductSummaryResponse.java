package com.inventory.product;

import java.math.BigDecimal;

public record ProductSummaryResponse(
        long totalProducts, BigDecimal totalInventoryValue, BigDecimal averageStockAgeDays) {
}
