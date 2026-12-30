package com.inventory.product;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.SequenceGenerator;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

@Entity
@Table(name = "product", uniqueConstraints = @UniqueConstraint(
        name = "uk_product_sku_purchase_date", columnNames = {"sku", "purchase_date"}))
public class Product {

    public static final int SKU_LENGTH = 100;
    public static final int NAME_LENGTH = 255;
    public static final int CATEGORY_LENGTH = 100;
    public static final int PRICE_PRECISION = 15;
    public static final int PRICE_SCALE = 2;

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "product_seq")
    @SequenceGenerator(name = "product_seq", sequenceName = "product_seq", allocationSize = 50)
    private Long id;

    @Column(nullable = false, length = SKU_LENGTH)
    private String sku;

    @Column(nullable = false, length = NAME_LENGTH)
    private String name;

    @Column(nullable = false, length = CATEGORY_LENGTH)
    private String category;

    @Column(name = "purchase_date", nullable = false)
    private LocalDate purchaseDate;

    @Column(name = "unit_price", nullable = false, precision = PRICE_PRECISION, scale = PRICE_SCALE)
    private BigDecimal unitPrice;

    @Column(nullable = false)
    private int quantity;

    protected Product() {
        // Required by JPA
    }

    public Product(NewProduct data) {
        this.sku = data.sku();
        this.name = data.name();
        this.category = data.category();
        this.purchaseDate = data.purchaseDate();
        this.unitPrice = data.unitPrice();
        this.quantity = data.quantity();
    }

    public Long getId() {
        return id;
    }

    public String getSku() {
        return sku;
    }

    public String getName() {
        return name;
    }

    public String getCategory() {
        return category;
    }

    public LocalDate getPurchaseDate() {
        return purchaseDate;
    }

    public BigDecimal getUnitPrice() {
        return unitPrice;
    }

    public int getQuantity() {
        return quantity;
    }
}
