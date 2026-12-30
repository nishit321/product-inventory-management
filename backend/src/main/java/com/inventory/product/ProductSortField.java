package com.inventory.product;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import com.inventory.common.error.BadRequestException;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

/** Maps the sort fields exposed by the API to entity properties. */
enum ProductSortField {
    PRODUCT_SKU("productSku", "sku", Kind.TEXT),
    PRODUCT_NAME("productName", "name", Kind.TEXT),
    CATEGORY("category", "category", Kind.TEXT),
    PURCHASE_DATE("purchaseDate", "purchaseDate", Kind.NATURAL),
    UNIT_PRICE("unitPrice", "unitPrice", Kind.NATURAL),
    QUANTITY("quantity", "quantity", Kind.NATURAL),
    /** Calculated from the purchase date: the older the date, the higher the age. */
    STOCK_AGE_DAYS("stockAgeDays", "purchaseDate", Kind.REVERSED);

    private enum Kind { TEXT, NATURAL, REVERSED }

    private final String apiName;
    private final String property;
    private final Kind kind;

    ProductSortField(String apiName, String property, Kind kind) {
        this.apiName = apiName;
        this.property = property;
        this.kind = kind;
    }

    static Pageable toEntityPageable(Pageable pageable) {
        List<Sort.Order> orders = new ArrayList<>();
        pageable.getSort().forEach(order -> orders.add(fromApiName(order.getProperty()).toOrder(order.getDirection())));
        // A unique last key keeps pages stable when the sorted values are equal.
        orders.add(Sort.Order.asc("id"));
        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), Sort.by(orders));
    }

    private Sort.Order toOrder(Sort.Direction direction) {
        return switch (kind) {
            case TEXT -> new Sort.Order(direction, property).ignoreCase();
            case NATURAL -> new Sort.Order(direction, property);
            case REVERSED -> new Sort.Order(direction, property).reverse();
        };
    }

    private static ProductSortField fromApiName(String name) {
        return Arrays.stream(values())
                .filter(field -> field.apiName.equals(name))
                .findFirst()
                .orElseThrow(() -> new BadRequestException("Cannot sort by '%s'. Allowed fields: %s.".formatted(
                        name, Arrays.stream(values()).map(field -> field.apiName).collect(Collectors.joining(", ")))));
    }
}
