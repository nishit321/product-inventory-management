package com.inventory.productimport.excel;

/** Columns an import file must contain. They may appear in any order. */
public enum ProductColumn {
    PRODUCT_SKU("Product SKU"),
    PRODUCT_NAME("Product Name"),
    CATEGORY("Category"),
    PURCHASE_DATE("Purchase Date"),
    UNIT_PRICE("Unit Price"),
    QUANTITY("Quantity");

    private final String header;

    ProductColumn(String header) {
        this.header = header;
    }

    public String header() {
        return header;
    }
}
