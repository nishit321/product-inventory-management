package com.inventory.productimport;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import com.inventory.product.NewProduct;
import com.inventory.product.ProductKey;
import com.inventory.product.ProductService;
import com.inventory.productimport.excel.ExcelProductReader;
import com.inventory.productimport.excel.ProductColumn;
import com.inventory.productimport.excel.SheetRow;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

/** Imports the valid rows of a file and reports the others. */
@Service
public class ProductImportService {

    private static final Logger log = LoggerFactory.getLogger(ProductImportService.class);

    private static final String KEY_COLUMNS =
            ProductColumn.PRODUCT_SKU.header() + " + " + ProductColumn.PURCHASE_DATE.header();

    private final ExcelProductReader reader;
    private final ProductRowMapper rowMapper;
    private final ProductService productService;

    ProductImportService(ExcelProductReader reader, ProductRowMapper rowMapper, ProductService productService) {
        this.reader = reader;
        this.rowMapper = rowMapper;
        this.productService = productService;
    }

    private record Candidate(int row, NewProduct product) {
    }

    public ImportResult importFile(InputStream input) {
        List<SheetRow> rows = reader.read(input);
        List<ImportError> errors = new ArrayList<>();
        Map<ProductKey, Candidate> candidates = collectCandidates(rows, errors);

        List<NewProduct> products = candidates.values().stream().map(Candidate::product).toList();
        for (ProductKey existing : productService.saveNew(products)) {
            Candidate candidate = candidates.remove(existing);
            errors.add(duplicate(candidate.row(), existing, "already exists in the inventory"));
        }

        errors.sort(Comparator.comparingInt(ImportError::row));
        int imported = candidates.size();
        log.info("Import finished: {} of {} rows imported", imported, rows.size());
        return new ImportResult(rows.size(), imported, rows.size() - imported, errors);
    }

    /** Validates each row and keeps the first valid one for each key. */
    private Map<ProductKey, Candidate> collectCandidates(List<SheetRow> rows, List<ImportError> errors) {
        Map<ProductKey, Candidate> candidates = new LinkedHashMap<>();
        for (SheetRow row : rows) {
            switch (rowMapper.map(row)) {
                case ProductRowMapper.Result.Invalid(List<ImportError> rowErrors) -> errors.addAll(rowErrors);
                case ProductRowMapper.Result.Valid(NewProduct product) -> {
                    Candidate first = candidates.putIfAbsent(product.key(), new Candidate(row.number(), product));
                    if (first != null) {
                        errors.add(duplicate(row.number(), product.key(), "is already used in row " + first.row()));
                    }
                }
            }
        }
        return candidates;
    }

    private static ImportError duplicate(int row, ProductKey key, String reason) {
        return new ImportError(row, KEY_COLUMNS, ImportError.Type.DUPLICATE,
                "Duplicate entry: %s with purchase date %s %s".formatted(key.sku(), key.purchaseDate(), reason));
    }
}
