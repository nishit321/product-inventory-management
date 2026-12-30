package com.inventory.product;

import java.time.LocalDate;

/** Business key: a SKU may appear only once per purchase date. */
public record ProductKey(String sku, LocalDate purchaseDate) {
}
