package com.inventory.product;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

import jakarta.persistence.criteria.Predicate;
import jakarta.validation.constraints.AssertTrue;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.util.StringUtils;

/**
 * Optional list filters, combined with AND. Ranges include both ends.
 *
 * @param search text contained in the SKU or name, ignoring case
 */
public record ProductFilter(
        String search,
        String category,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchasedFrom,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate purchasedTo,
        BigDecimal minPrice,
        BigDecimal maxPrice) {

    private static final char ESCAPE = '\\';

    @AssertTrue(message = "The start date cannot be after the end date.")
    public boolean isDateRangeValid() {
        return isOrdered(purchasedFrom, purchasedTo);
    }

    @AssertTrue(message = "The minimum price cannot be higher than the maximum price.")
    public boolean isPriceRangeValid() {
        return isOrdered(minPrice, maxPrice);
    }

    private static <T extends Comparable<? super T>> boolean isOrdered(T from, T to) {
        return from == null || to == null || from.compareTo(to) <= 0;
    }

    Specification<Product> toSpecification() {
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (StringUtils.hasText(search)) {
                var pattern = cb.lower(cb.literal("%" + escapeWildcards(search.strip()) + "%"));
                predicates.add(cb.or(
                        cb.like(cb.lower(root.get("sku")), pattern, ESCAPE),
                        cb.like(cb.lower(root.get("name")), pattern, ESCAPE)));
            }
            if (StringUtils.hasText(category)) {
                predicates.add(cb.equal(root.get("category"), category));
            }
            if (purchasedFrom != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("purchaseDate"), purchasedFrom));
            }
            if (purchasedTo != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("purchaseDate"), purchasedTo));
            }
            if (minPrice != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("unitPrice"), minPrice));
            }
            if (maxPrice != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("unitPrice"), maxPrice));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
    }

    /** Makes % and _ match literally. */
    private static String escapeWildcards(String text) {
        return text.replaceAll("[\\\\%_]", "\\\\$0");
    }
}
