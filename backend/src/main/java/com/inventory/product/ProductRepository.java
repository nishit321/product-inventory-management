package com.inventory.product;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collection;
import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;

interface ProductRepository extends JpaRepository<Product, Long>, JpaSpecificationExecutor<Product> {

    @Query("select distinct p.category from Product p order by p.category")
    List<String> findCategories();

    @Query("select new com.inventory.product.ProductKey(p.sku, p.purchaseDate) from Product p where p.sku in :skus")
    List<ProductKey> findKeysBySkuIn(Collection<String> skus);

    /** Aggregated in the database so the figures cover all products, not just the visible page. */
    @Query(nativeQuery = true, value = """
            SELECT count(*)                                                       AS "totalProducts",
                   coalesce(sum(unit_price * quantity), 0)                        AS "totalInventoryValue",
                   coalesce(round(avg(cast(:today AS date) - purchase_date), 1), 0) AS "averageStockAgeDays"
            FROM product
            """)
    Totals calculateTotals(LocalDate today);

    interface Totals {
        long getTotalProducts();

        BigDecimal getTotalInventoryValue();

        BigDecimal getAverageStockAgeDays();
    }
}
