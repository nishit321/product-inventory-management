package com.inventory.product;

import java.math.BigDecimal;
import java.time.LocalDate;

/** Validated product data that has not been saved yet. */
public record NewProduct(
        String sku, String name, String category, LocalDate purchaseDate, BigDecimal unitPrice, int quantity) {

    public ProductKey key() {
        return new ProductKey(sku, purchaseDate);
    }
}
