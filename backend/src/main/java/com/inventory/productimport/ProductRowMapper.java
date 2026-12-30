package com.inventory.productimport;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import com.inventory.product.NewProduct;
import com.inventory.product.Product;
import com.inventory.productimport.excel.CellContent;
import com.inventory.productimport.excel.ProductColumn;
import com.inventory.productimport.excel.SheetRow;
import org.springframework.stereotype.Component;

/** Turns a sheet row into a product, reporting every invalid cell instead of stopping at the first. */
@Component
class ProductRowMapper {

    private final CellParser parser;

    ProductRowMapper(CellParser parser) {
        this.parser = parser;
    }

    sealed interface Result {
        record Valid(NewProduct product) implements Result {
        }

        record Invalid(List<ImportError> errors) implements Result {
        }
    }

    Result map(SheetRow row) {
        List<ImportError> errors = new ArrayList<>();

        String sku = parse(row, ProductColumn.PRODUCT_SKU, cell -> parser.text(cell, Product.SKU_LENGTH), errors);
        String name = parse(row, ProductColumn.PRODUCT_NAME, cell -> parser.text(cell, Product.NAME_LENGTH), errors);
        String category = parse(row, ProductColumn.CATEGORY, cell -> parser.text(cell, Product.CATEGORY_LENGTH), errors);
        LocalDate purchaseDate = parse(row, ProductColumn.PURCHASE_DATE, parser::pastOrPresentDate, errors);
        BigDecimal unitPrice = parse(row, ProductColumn.UNIT_PRICE, parser::price, errors);
        Integer quantity = parse(row, ProductColumn.QUANTITY, parser::wholeNumber, errors);

        return errors.isEmpty()
                ? new Result.Valid(new NewProduct(sku, name, category, purchaseDate, unitPrice, quantity))
                : new Result.Invalid(errors);
    }

    private static <T> T parse(
            SheetRow row, ProductColumn column, Function<CellContent, T> parser, List<ImportError> errors) {
        try {
            return parser.apply(row.cell(column));
        } catch (InvalidCellException ex) {
            errors.add(new ImportError(row.number(), column.header(), ex.type(), ex.getMessage()));
            return null;
        }
    }
}
