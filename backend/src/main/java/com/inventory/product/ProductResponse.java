package com.inventory.product;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public record ProductResponse(
        Long id,
        String productSku,
        String productName,
        String category,
        LocalDate purchaseDate,
        BigDecimal unitPrice,
        int quantity,
        long stockAgeDays) {

    public static ProductResponse from(Product product, LocalDate today) {
        return new ProductResponse(
                product.getId(),
                product.getSku(),
                product.getName(),
                product.getCategory(),
                product.getPurchaseDate(),
                product.getUnitPrice(),
                product.getQuantity(),
                ChronoUnit.DAYS.between(product.getPurchaseDate(), today));
    }
}
