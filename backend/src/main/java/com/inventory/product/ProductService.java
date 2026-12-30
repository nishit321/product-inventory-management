package com.inventory.product;

import java.time.Clock;
import java.time.LocalDate;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository repository;
    private final Clock clock;

    ProductService(ProductRepository repository, Clock clock) {
        this.repository = repository;
        this.clock = clock;
    }

    public Page<ProductResponse> findAll(ProductFilter filter, Pageable pageable) {
        LocalDate today = LocalDate.now(clock);
        return repository.findAll(filter.toSpecification(), ProductSortField.toEntityPageable(pageable))
                .map(product -> ProductResponse.from(product, today));
    }

    public List<String> findCategories() {
        return repository.findCategories();
    }

    public ProductSummaryResponse summarize() {
        ProductRepository.Totals totals = repository.calculateTotals(LocalDate.now(clock));
        return new ProductSummaryResponse(
                totals.getTotalProducts(), totals.getTotalInventoryValue(), totals.getAverageStockAgeDays());
    }

    /**
     * Saves the products whose key is not in the database yet.
     *
     * @param products products with distinct keys
     * @return keys that already existed and were therefore not saved
     */
    @Transactional
    public Set<ProductKey> saveNew(Collection<NewProduct> products) {
        if (products.isEmpty()) {
            return Set.of();
        }
        Set<String> skus = products.stream().map(NewProduct::sku).collect(Collectors.toSet());
        Set<ProductKey> existing = new HashSet<>(repository.findKeysBySkuIn(skus));

        repository.saveAll(products.stream()
                .filter(product -> !existing.contains(product.key()))
                .map(Product::new)
                .toList());

        existing.retainAll(products.stream().map(NewProduct::key).collect(Collectors.toSet()));
        return existing;
    }
}
